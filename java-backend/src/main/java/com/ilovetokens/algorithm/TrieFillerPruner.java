package com.ilovetokens.algorithm;

import java.util.*;

/**
 * High-Speed Trie Algorithm for multi-word conversational fluff removal.
 * Prunes polite preambles, redundant directives, and conversational boilerplate in O(N) time.
 */
public class TrieFillerPruner {

    private static class TrieNode {
        Map<String, TrieNode> children = new HashMap<>();
        boolean isEndOfPhrase = false;
        String replacement = "";
    }

    private final TrieNode root = new TrieNode();

    public TrieFillerPruner() {
        initDefaultRules();
    }

    public void insertPhrase(String phrase, String replacement) {
        String[] words = phrase.toLowerCase().trim().split("\\s+");
        TrieNode current = root;
        for (String word : words) {
            current = current.children.computeIfAbsent(word, k -> new TrieNode());
        }
        current.isEndOfPhrase = true;
        current.replacement = replacement;
    }

    private void initDefaultRules() {
        // Conversational pleasantries, preambles & apologies
        insertPhrase("please kindly note that", "");
        insertPhrase("as an ai language model", "");
        insertPhrase("as an advanced ai assistant", "");
        insertPhrase("as an ai assistant", "");
        insertPhrase("as an artificial intelligence", "");
        insertPhrase("it is extremely important for you to", "ensure you");
        insertPhrase("it is very crucial to", "ensure");
        insertPhrase("it is important to remember that", "");
        insertPhrase("it should be noted that", "");
        insertPhrase("it goes without saying that", "");
        insertPhrase("take into consideration that", "consider");
        insertPhrase("could you please be so kind as to", "");
        insertPhrase("i was wondering if you could please", "");
        insertPhrase("i would appreciate it if you could", "");
        insertPhrase("i would be very grateful if you could", "");
        insertPhrase("hope you are having a wonderful day", "");
        insertPhrase("hope you are doing well", "");
        insertPhrase("hello! you are an advanced", "You are an");
        insertPhrase("in order to ensure that", "to ensure");
        insertPhrase("in order to make sure that", "to ensure");
        insertPhrase("for the purpose of", "for");
        insertPhrase("in a comprehensive and detailed manner", "concisely");
        insertPhrase("in great detail", "");
        insertPhrase("step by step in detail", "step by step");
        insertPhrase("please make sure that you", "");
        insertPhrase("please be so kind as to", "");
        insertPhrase("please provide me with", "provide");
        insertPhrase("could you kindly provide", "provide");
        insertPhrase("always remember that", "");
        insertPhrase("keep in mind that", "");
        insertPhrase("under no circumstances should you ever", "do not");
        insertPhrase("at all times", "");
        insertPhrase("if you understand these instructions", "");
        insertPhrase("feel free to", "");
        insertPhrase("as stated in the previous section", "");
        insertPhrase("welcome to the official", "");
        insertPhrase("in this section we will explain", "");
        insertPhrase("without further ado", "");
        insertPhrase("due to the fact that", "because");
        insertPhrase("in light of the fact that", "since");
    }

    /**
     * Scans and prunes conversational bloat in a single forward pass.
     */
    public String prune(String input) {
        if (input == null || input.isBlank()) return input;

        String[] tokens = input.split("(?<=\\s)|(?=\\s)");
        StringBuilder result = new StringBuilder();
        int i = 0;

        while (i < tokens.length) {
            String token = tokens[i];
            String cleanWord = token.trim().toLowerCase().replaceAll("[^a-zA-Z0-9]", "");

            if (cleanWord.isEmpty() || !root.children.containsKey(cleanWord)) {
                result.append(token);
                i++;
                continue;
            }

            // Attempt longest phrase match in Trie
            TrieNode current = root;
            int matchEnd = -1;
            String replacement = "";
            int j = i;

            while (j < tokens.length) {
                String subToken = tokens[j].trim().toLowerCase().replaceAll("[^a-zA-Z0-9]", "");
                if (subToken.isEmpty()) {
                    j++;
                    continue;
                }

                if (current.children.containsKey(subToken)) {
                    current = current.children.get(subToken);
                    if (current.isEndOfPhrase) {
                        matchEnd = j;
                        replacement = current.replacement;
                    }
                    j++;
                } else {
                    break;
                }
            }

            if (matchEnd != -1) {
                if (!replacement.isEmpty()) {
                    result.append(replacement).append(" ");
                }
                i = matchEnd + 1;
            } else {
                result.append(token);
                i++;
            }
        }

        // Clean up multi-space artifacts
        return result.toString().replaceAll(" +", " ").replaceAll("\\n\\s+\\n", "\n\n").trim();
    }
}
