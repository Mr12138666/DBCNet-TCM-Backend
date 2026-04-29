package com.diagnoai.project.controller;

import com.diagnoai.project.aspect.ApiOperationLog;
import com.diagnoai.project.model.vo.tcm.ClinicalInferenceRequest;
import com.diagnoai.project.model.vo.tcm.ClinicalInferenceResponse;
import com.diagnoai.project.model.vo.tcm.ConstitutionScreeningResponse;
import com.diagnoai.project.service.TcmDiagnosisService;
import com.diagnoai.project.utils.Response;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v1")
@Slf4j
public class TcmDiagnosisController {

    @Resource
    private TcmDiagnosisService tcmDiagnosisService;

    /**
     * 临床辨证推理
     */
    @PostMapping("/clinical/inference")
    @ApiOperationLog(description = "临床辨证推理")
    public Response<ClinicalInferenceResponse> clinicalInference(
            @RequestBody @Validated ClinicalInferenceRequest request) {
        ClinicalInferenceResponse result = tcmDiagnosisService.clinicalInference(request);
        return Response.success(result);
    }

    /**
     * 体质筛查（舌象图片 + 问卷）
     */
    @PostMapping(value = "/constitution/screening", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiOperationLog(description = "体质筛查")
    public Response<ConstitutionScreeningResponse> constitutionScreening(
            @RequestPart(value = "tongue_image", required = false) MultipartFile tongueImage,
            @RequestPart("questionnaire") String questionnaire) {
        ConstitutionScreeningResponse result =
                tcmDiagnosisService.constitutionScreening(tongueImage, questionnaire);
        return Response.success(result);
    }
}
