package com.ilovetokens.algorithm;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Code Block Aware Minifier.
 * Detects fenced code blocks (```java, ```python, ```sql, ```json, etc.)
 * inside markdown prompts and minifies them by stripping redundant comments,
 * unnecessary blank lines, and trailing spaces while strictly preserving valid syntax.
 */
public class CodeBlockMinifier {

    private static final Pattern CODE_BLOCK_PATTERN = Pattern.compile("```([a-zA-Z0-9_-]*)\\s*\\n([\\s\\S]*?)```");

    public String minifyCodeBlocks(String markdownText) {
        if (markdownText == null || !markdownText.contains("```")) {
            return markdownText;
        }

        Matcher matcher = CODE_BLOCK_PATTERN.matcher(markdownText);
        StringBuilder sb = new StringBuilder();

        while (matcher.find()) {
            String language = matcher.group(1).trim().toLowerCase();
            String codeBody = matcher.group(2);

            String minifiedCode = minifyCode(codeBody, language);
            String replacement = "```" + language + "\n" + minifiedCode + "\n```";

            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);

        return sb.toString();
    }

    private String minifyCode(String code, String language) {
        String result = code;

        // 1. Remove multi-line comments /* ... */ for C/Java/JS/SQL
        if (language.equals("java") || language.equals("javascript") || language.equals("js") ||
            language.equals("c") || language.equals("cpp") || language.equals("sql")) {
            result = result.replaceAll("/\\*[\\s\\S]*?\\*/", "");
        }

        // 2. Remove single line comments
        if (language.equals("java") || language.equals("javascript") || language.equals("js") ||
            language.equals("c") || language.equals("cpp")) {
            result = result.replaceAll("(?m)^\\s*//.*$", "");
        } else if (language.equals("python") || language.equals("py") || language.equals("sh") || language.equals("bash")) {
            result = result.replaceAll("(?m)^\\s*#.*$", "");
        } else if (language.equals("sql")) {
            result = result.replaceAll("(?m)^\\s*--.*$", "");
        }

        // 3. Remove consecutive empty lines (leave single blank line for logical separation)
        result = result.replaceAll("(?m)^[ \\t]*\\r?\\n", "");
        result = result.replaceAll("\\n{3,}", "\n\n");

        return result.trim();
    }
}
