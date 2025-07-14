package com.webcrawler.service;

import com.webcrawler.entity.CrawlData;
import com.webcrawler.repository.CrawlDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChangeDetectionService {

    private final CrawlDataRepository crawlDataRepository;

    @Value("${webcrawler.change-detection.similarity-threshold:0.85}")
    private double similarityThreshold;

    @Value("${webcrawler.change-detection.enable-fuzzy-matching:true}")
    private boolean enableFuzzyMatching;

    @Value("${webcrawler.change-detection.ignore-minor-changes:true}")
    private boolean ignoreMinorChanges;

    @Value("${webcrawler.change-detection.max-comparison-age-hours:72}")
    private int maxComparisonAgeHours;

    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern SPECIAL_CHARS_PATTERN = Pattern.compile("[^\\w\\s]");
    private static final Pattern TIMESTAMP_PATTERN = Pattern.compile("\\d{1,2}[:/]\\d{1,2}[:/]\\d{2,4}|\\d{4}-\\d{2}-\\d{2}");

    public boolean isNewOrChanged(CrawlData newData) {
        try {
            Optional<CrawlData> exactMatch = crawlDataRepository.findByContentHash(newData.getContentHash());
            if (exactMatch.isPresent()) {
                return handleExactMatch(exactMatch.get(), newData);
            }

            if (enableFuzzyMatching) {
                return checkForSimilarContent(newData);
            }

            log.debug("New content detected for hash: {}", newData.getContentHash());
            return true;

        } catch (Exception e) {
            log.error("Error in change detection for content: {}", newData.getTitle(), e);
            return true;
        }
    }

    private boolean handleExactMatch(CrawlData existing, CrawlData newData) {
        List<String> changes = new ArrayList<>();

        if (!Objects.equals(existing.getTitle(), newData.getTitle())) {
            changes.add(String.format("Title: '%s' -> '%s'", existing.getTitle(), newData.getTitle()));
        }

        if (!Objects.equals(existing.getSourceUrl(), newData.getSourceUrl())) {
            changes.add(String.format("URL: '%s' -> '%s'", existing.getSourceUrl(), newData.getSourceUrl()));
        }

        if (hasMetadataChanged(existing.getMetadata(), newData.getMetadata())) {
            changes.add("Metadata changed");
        }

        if (isContentStale(existing)) {
            changes.add("Content is stale");
        }

        if (!changes.isEmpty()) {
            log.debug("Changes detected for existing content: {}", String.join(", ", changes));
            return true;
        }

        log.debug("No significant changes detected for existing content");
        return false;
    }

    private boolean checkForSimilarContent(CrawlData newData) {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(maxComparisonAgeHours);
        List<CrawlData> recentContent = crawlDataRepository
                .findRecentDataForWebsite(newData.getWebsite(), cutoff);

        if (recentContent.isEmpty()) {
            log.debug("No recent content found for comparison");
            return true;
        }

        SimilarityResult bestMatch = findBestMatch(newData, recentContent);

        if (bestMatch.similarity >= similarityThreshold) {
            log.debug("Similar content found (similarity: {:.2f}): {} vs {}",
                    bestMatch.similarity, newData.getTitle(), bestMatch.data.getTitle());

            if (ignoreMinorChanges && isMinorChange(newData, bestMatch.data, bestMatch.similarity)) {
                log.debug("Ignoring minor change");
                return false;
            }

            log.debug("Significant change detected despite similarity");
            return true;
        }

        log.debug("No similar content found above threshold ({:.2f})", similarityThreshold);
        return true;
    }

    private SimilarityResult findBestMatch(CrawlData newData, List<CrawlData> candidates) {
        double bestSimilarity = 0.0;
        CrawlData bestMatch = null;

        String normalizedNewContent = normalizeContent(newData.getContent());
        String normalizedNewTitle = normalizeContent(newData.getTitle());

        for (CrawlData candidate : candidates) {
            if (Objects.equals(newData.getSourceUrl(), candidate.getSourceUrl())) {
                continue;
            }

            double contentSimilarity = calculateAdvancedSimilarity(
                    normalizedNewContent,
                    normalizeContent(candidate.getContent())
            );

            double titleSimilarity = calculateAdvancedSimilarity(
                    normalizedNewTitle,
                    normalizeContent(candidate.getTitle())
            );

            double overallSimilarity = (contentSimilarity * 0.7) + (titleSimilarity * 0.3);

            if (overallSimilarity > bestSimilarity) {
                bestSimilarity = overallSimilarity;
                bestMatch = candidate;
            }
        }

        return new SimilarityResult(bestMatch, bestSimilarity);
    }

    public double calculateAdvancedSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null) {
            return 0.0;
        }

        if (text1.equals(text2)) {
            return 1.0;
        }

        String norm1 = normalizeContent(text1);
        String norm2 = normalizeContent(text2);

        if (norm1.isEmpty() || norm2.isEmpty()) {
            return 0.0;
        }

        double jaccardSimilarity = calculateJaccardSimilarity(norm1, norm2);
        double cosineSimilarity = calculateCosineSimilarity(norm1, norm2);
        double levenshteinSimilarity = calculateLevenshteinSimilarity(norm1, norm2);

        return Math.max(Math.max(jaccardSimilarity, cosineSimilarity), levenshteinSimilarity);
    }

    private String normalizeContent(String content) {
        if (content == null) {
            return "";
        }

        return content
                .toLowerCase()
                .replaceAll(HTML_TAG_PATTERN.pattern(), " ")  // Remove HTML tags
                .replaceAll(TIMESTAMP_PATTERN.pattern(), "")  // Remove timestamps
                .replaceAll(SPECIAL_CHARS_PATTERN.pattern(), " ")  // Remove special characters
                .replaceAll(WHITESPACE_PATTERN.pattern(), " ")  // Normalize whitespace
                .trim();
    }

    private double calculateJaccardSimilarity(String text1, String text2) {
        Set<String> words1 = new HashSet<>(Arrays.asList(text1.split("\\s+")));
        Set<String> words2 = new HashSet<>(Arrays.asList(text2.split("\\s+")));

        Set<String> intersection = new HashSet<>(words1);
        intersection.retainAll(words2);

        Set<String> union = new HashSet<>(words1);
        union.addAll(words2);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    private double calculateCosineSimilarity(String text1, String text2) {
        Map<String, Integer> freq1 = getWordFrequency(text1);
        Map<String, Integer> freq2 = getWordFrequency(text2);

        Set<String> allWords = new HashSet<>();
        allWords.addAll(freq1.keySet());
        allWords.addAll(freq2.keySet());

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (String word : allWords) {
            int count1 = freq1.getOrDefault(word, 0);
            int count2 = freq2.getOrDefault(word, 0);

            dotProduct += count1 * count2;
            norm1 += count1 * count1;
            norm2 += count2 * count2;
        }

        if (norm1 == 0.0 || norm2 == 0.0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    private Map<String, Integer> getWordFrequency(String text) {
        return Arrays.stream(text.split("\\s+"))
                .filter(word -> !word.isEmpty())
                .collect(Collectors.toMap(
                        word -> word,
                        word -> 1,
                        Integer::sum
                ));
    }

    private double calculateLevenshteinSimilarity(String s1, String s2) {
        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) {
            return 1.0;
        }

        int distance = levenshteinDistance(s1, s2);
        return 1.0 - (double) distance / maxLength;
    }

    private int levenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }

        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                if (s1.charAt(i - 1) == s2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(Math.min(dp[i - 1][j], dp[i][j - 1]), dp[i - 1][j - 1]);
                }
            }
        }

        return dp[s1.length()][s2.length()];
    }

    private boolean hasMetadataChanged(String metadata1, String metadata2) {
        return !Objects.equals(metadata1, metadata2);
    }

    private boolean isContentStale(CrawlData existingData) {
        if (existingData.getCrawledAt() == null) {
            return false;
        }

        long hoursSinceCrawl = ChronoUnit.HOURS.between(existingData.getCrawledAt(), LocalDateTime.now());
        return hoursSinceCrawl > maxComparisonAgeHours;
    }

    private boolean isMinorChange(CrawlData newData, CrawlData existingData, double similarity) {

        if (similarity < 0.95) {
            return false;
        }

        int lengthDiff = Math.abs(
                (newData.getContent() != null ? newData.getContent().length() : 0) -
                        (existingData.getContent() != null ? existingData.getContent().length() : 0)
        );

        int maxLength = Math.max(
                newData.getContent() != null ? newData.getContent().length() : 0,
                existingData.getContent() != null ? existingData.getContent().length() : 0
        );

        if (maxLength > 0 && (double) lengthDiff / maxLength > 0.1) {
            return false;
        }

        double titleSimilarity = calculateAdvancedSimilarity(
                newData.getTitle(),
                existingData.getTitle()
        );

        return titleSimilarity > 0.9;
    }
        private record SimilarityResult(CrawlData data, double similarity) {
    }

}