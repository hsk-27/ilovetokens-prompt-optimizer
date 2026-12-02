package com.ilovetokens.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class CompressionRequest {
    private String title;
    private String prompt;
    private String mode; // CONSERVATIVE, BALANCED, AGGRESSIVE
    private boolean removeFluff;
    private boolean enableGraphCentrality;
    private boolean minifyWhitespace;
    private boolean minifyCode;
    private boolean pruneFewShot;
    private boolean agenticMode;
    private boolean enableGenerativeRefine;
    private Set<Integer> forceKeepNodes;
    private Set<Integer> forcePruneNodes;

    public CompressionRequest(String title, String prompt, String mode, boolean removeFluff,
                              boolean enableGraphCentrality, boolean minifyWhitespace,
                              boolean minifyCode, boolean pruneFewShot,
                              Set<Integer> forceKeepNodes, Set<Integer> forcePruneNodes) {
        this(title, prompt, mode, removeFluff, enableGraphCentrality, minifyWhitespace,
                minifyCode, pruneFewShot, true, true, forceKeepNodes, forcePruneNodes);
    }

    public CompressionRequest(String title, String prompt, String mode, boolean removeFluff,
                              boolean enableGraphCentrality, boolean minifyWhitespace,
                              boolean minifyCode, boolean pruneFewShot,
                              boolean agenticMode, boolean enableGenerativeRefine,
                              Set<Integer> forceKeepNodes, Set<Integer> forcePruneNodes) {
        this.title = title != null && !title.isBlank() ? title : "Custom Prompt Optimization";
        this.prompt = prompt != null ? prompt : "";
        this.mode = mode != null ? mode.toUpperCase() : "BALANCED";
        this.removeFluff = removeFluff;
        this.enableGraphCentrality = enableGraphCentrality;
        this.minifyWhitespace = minifyWhitespace;
        this.minifyCode = minifyCode;
        this.pruneFewShot = pruneFewShot;
        this.agenticMode = agenticMode;
        this.enableGenerativeRefine = enableGenerativeRefine;
        this.forceKeepNodes = forceKeepNodes != null ? forceKeepNodes : new HashSet<>();
        this.forcePruneNodes = forcePruneNodes != null ? forcePruneNodes : new HashSet<>();
    }

    public String getTitle() { return title; }
    public String getPrompt() { return prompt; }
    public String getMode() { return mode; }
    public boolean isRemoveFluff() { return removeFluff; }
    public boolean isEnableGraphCentrality() { return enableGraphCentrality; }
    public boolean isMinifyWhitespace() { return minifyWhitespace; }
    public boolean isMinifyCode() { return minifyCode; }
    public boolean isPruneFewShot() { return pruneFewShot; }
    public boolean isAgenticMode() { return agenticMode; }
    public boolean isEnableGenerativeRefine() { return enableGenerativeRefine; }
    public Set<Integer> getForceKeepNodes() { return forceKeepNodes; }
    public Set<Integer> getForcePruneNodes() { return forcePruneNodes; }
}
