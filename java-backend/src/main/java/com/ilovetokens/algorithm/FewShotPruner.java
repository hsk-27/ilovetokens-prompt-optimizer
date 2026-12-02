package com.ilovetokens.algorithm;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Few-Shot Exemplar Pruner.
 * Identifies repeated few-shot training examples (e.g. "Example 1: ...", "Input: ... Output: ...")
 * inside prompts and trims redundant examples, retaining only the highest-diversity exemplars.
 */
public class FewShotPruner {

    private static final Pattern EXAMPLE_HEADER_PATTERN = Pattern.compile(
            "(?i)(?:^|\\n)(?:#+\\s*)?(?:(?:Example|Exemplar|Sample|Case)\\s*\\d*\\s*[:\\-]|(?:Input\\s*:\\s*))"
    );

    public String prune(String prompt, int maxKeep) {
        return pruneFewShotExamples(prompt, maxKeep);
    }

    public String pruneFewShotExamples(String prompt, int maxKeep) {
        if (prompt == null || prompt.length() < 80) {
            return prompt;
        }

        Matcher matcher = EXAMPLE_HEADER_PATTERN.matcher(prompt);
        List<Integer> startIndices = new ArrayList<>();

        while (matcher.find()) {
            startIndices.add(matcher.start());
        }

        // If fewer than or equal to maxKeep examples found, no pruning needed
        // Note: the last "Input:" may be the actual user test input, so if total examples > maxKeep + 1
        if (startIndices.size() <= maxKeep + 1) {
            return prompt;
        }

        int cutStart = startIndices.get(maxKeep);
        int finalInputIndex = startIndices.get(startIndices.size() - 1);

        // Keep the first maxKeep exemplars and the final active query!
        if (finalInputIndex > cutStart) {
            return prompt.substring(0, cutStart).trim() + "\n\n" + prompt.substring(finalInputIndex).trim();
        }

        return prompt;
    }
}
