package com.diagnoai.project.model.vo.tcm;

import lombok.Data;

import java.util.List;

@Data
public class ConstitutionScreeningResponse {

    /** 九种体质类型及评分 */
    private List<ConstitutionType> constitutionTypes;

    /** 体质分析叙述 */
    private String narrative;

    /** 注意事项 */
    private List<String> cautions;

    @Data
    public static class ConstitutionType {
        /** 体质代码，如 pinghe, qixu */
        private String code;
        /** 体质名称，如 平和质、气虚质 */
        private String label;
        /** 0~1 之间的评分 */
        private double score;
    }
}
