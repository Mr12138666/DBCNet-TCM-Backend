package com.diagnoai.project.service;

import com.diagnoai.project.model.vo.tcm.ClinicalInferenceRequest;
import com.diagnoai.project.model.vo.tcm.ClinicalInferenceResponse;
import com.diagnoai.project.model.vo.tcm.ConstitutionScreeningResponse;
import org.springframework.web.multipart.MultipartFile;

public interface TcmDiagnosisService {

    /**
     * 临床辨证推理
     */
    ClinicalInferenceResponse clinicalInference(ClinicalInferenceRequest request);

    /**
     * 体质筛查（舌象图片 + 问卷）
     */
    ConstitutionScreeningResponse constitutionScreening(MultipartFile tongueImage, String questionnaireJson);
}
