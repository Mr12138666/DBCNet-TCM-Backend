package com.diagnoai.project.model.vo.tcm;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ClinicalInferenceRequest {

    @NotBlank(message = "主诉不能为空")
    private String chiefComplaint;

    /** 四诊合参笔记，可选 */
    private String fourExaminationsNotes;

    /** BCP-47; 默认 zh-CN */
    private String locale;
}
