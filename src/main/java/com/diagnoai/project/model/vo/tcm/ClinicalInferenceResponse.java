package com.diagnoai.project.model.vo.tcm;

import lombok.Data;

import java.util.List;

@Data
public class ClinicalInferenceResponse {

    /** 辨证分析叙述 */
    private String narrative;

    /** 证候标签，如 ["肝郁脾虚", "气滞湿阻"] */
    private List<String> syndromeLabels;

    /** 证据图：症状→证候→方剂→药味 */
    private EvidenceGraph evidenceGraph;

    /** 方剂示意 */
    private Prescription prescription;

    @Data
    public static class EvidenceGraph {
        private List<EvidenceNode> nodes;
        private List<EvidenceEdge> edges;
    }

    @Data
    public static class EvidenceNode {
        private String id;
        private String label;
        /** symptom | syndrome | formula | herb | other */
        private String role;
    }

    @Data
    public static class EvidenceEdge {
        private String source;
        private String target;
        /** 合参 | 立法 | 君臣佐使 等 */
        private String relation;
    }

    @Data
    public static class Prescription {
        /** 方意笺标题 */
        private String title;
        /** 红色数字印，如 叁、柒 */
        private String sealNumber;
        private List<PrescriptionLine> lines;
    }

    @Data
    public static class PrescriptionLine {
        private String herb;
        /** 如 "9g"、"先煎" */
        private String dosage;
    }
}
