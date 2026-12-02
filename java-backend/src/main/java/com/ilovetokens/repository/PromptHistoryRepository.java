package com.ilovetokens.repository;

import com.ilovetokens.model.CompressionResponse;
import com.ilovetokens.model.SavedPromptRecord;
import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PromptHistoryRepository {

    public void save(CompressionResponse job) {
        String sql = "INSERT INTO prompt_jobs (job_id, title, mode, original_prompt, compressed_prompt, " +
                     "original_tokens, compressed_tokens, tokens_saved, compression_ratio, semantic_score, " +
                     "latency_saved_ms, cost_saved_usd) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, job.getJobId());
            ps.setString(2, job.getTitle());
            ps.setString(3, job.getMode());
            ps.setString(4, job.getOriginalPrompt());
            ps.setString(5, job.getCompressedPrompt());
            ps.setInt(6, job.getOriginalTokens());
            ps.setInt(7, job.getCompressedTokens());
            ps.setInt(8, job.getTokensSaved());
            ps.setDouble(9, job.getCompressionRatio());
            ps.setDouble(10, job.getSemanticScore());
            ps.setInt(11, job.getLatencySavedMs());
            ps.setDouble(12, job.getCostSavedUsd());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<SavedPromptRecord> findRecent(int limit) {
        List<SavedPromptRecord> list = new ArrayList<>();
        String sql = "SELECT job_id, title, mode, original_tokens, compressed_tokens, tokens_saved, " +
                     "compression_ratio, semantic_score, cost_saved_usd, latency_saved_ms, created_at " +
                     "FROM prompt_jobs ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SavedPromptRecord(
                            rs.getString("job_id"),
                            rs.getString("title"),
                            rs.getString("mode"),
                            rs.getInt("original_tokens"),
                            rs.getInt("compressed_tokens"),
                            rs.getInt("tokens_saved"),
                            rs.getDouble("compression_ratio"),
                            rs.getDouble("semantic_score"),
                            rs.getDouble("cost_saved_usd"),
                            rs.getInt("latency_saved_ms"),
                            rs.getTimestamp("created_at").toLocalDateTime()
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public JSONArray getTemplates() {
        JSONArray arr = new JSONArray();
        String sql = "SELECT template_id, title, category, description, raw_prompt FROM prompt_templates ORDER BY template_id";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                JSONObject obj = new JSONObject();
                obj.put("templateId", rs.getString("template_id"));
                obj.put("title", rs.getString("title"));
                obj.put("category", rs.getString("category"));
                obj.put("description", rs.getString("description"));
                obj.put("rawPrompt", rs.getString("raw_prompt"));
                arr.put(obj);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return arr;
    }

    /**
     * Advanced SQL Analytics with Running Window Aggregations
     */
    public JSONObject getCumulativeStats() {
        JSONObject stats = new JSONObject();
        String sql = "SELECT " +
                     "COUNT(*) AS total_jobs, " +
                     "COALESCE(SUM(original_tokens), 0) AS total_original_tokens, " +
                     "COALESCE(SUM(compressed_tokens), 0) AS total_compressed_tokens, " +
                     "COALESCE(SUM(tokens_saved), 0) AS total_tokens_saved, " +
                     "COALESCE(AVG(compression_ratio), 0.0) AS avg_compression_ratio, " +
                     "COALESCE(AVG(semantic_score), 0.0) AS avg_semantic_retention, " +
                     "COALESCE(SUM(cost_saved_usd), 0.0) AS total_usd_saved " +
                     "FROM prompt_jobs";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                stats.put("totalJobs", rs.getInt("total_jobs"));
                stats.put("totalOriginalTokens", rs.getInt("total_original_tokens"));
                stats.put("totalCompressedTokens", rs.getInt("total_compressed_tokens"));
                stats.put("totalTokensSaved", rs.getInt("total_tokens_saved"));
                stats.put("avgCompressionRatio", Math.round(rs.getDouble("avg_compression_ratio") * 1000.0) / 10.0);
                stats.put("avgSemanticRetention", Math.round(rs.getDouble("avg_semantic_retention") * 1000.0) / 10.0);
                stats.put("totalUsdSaved", Math.round(rs.getDouble("total_usd_saved") * 10000.0) / 10000.0);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }
}
