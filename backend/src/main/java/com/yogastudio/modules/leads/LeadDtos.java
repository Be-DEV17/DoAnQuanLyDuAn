package com.yogastudio.modules.leads;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class LeadDtos {

    public record ConsultationRequest(
            @NotBlank(message = "Họ tên không được để trống") String fullName,
            @Email(message = "Email không đúng định dạng") String email,
            String phone,
            @NotBlank(message = "Vui lòng chọn hoặc nhập nhu cầu khóa học quan tâm") String interest,
            String message,
            String source,
            Boolean consentGiven
    ) {}

    public record FreeCourse7DaysRequest(
            @NotBlank(message = "Họ tên không được để trống") String fullName,
            @NotBlank(message = "Email không được để trống để nhận 7 video") @Email(message = "Email không đúng định dạng") String email,
            String phone,
            String source,
            Boolean consentGiven
    ) {}

    public record ContactRequest(
            @NotBlank(message = "Họ tên không được để trống") String fullName,
            @Email(message = "Email không đúng định dạng") String email,
            String phone,
            String subject,
            @NotBlank(message = "Nội dung yêu cầu không được để trống") String message,
            String source
    ) {}

    public record RecruitmentApplyRequest(
            @NotBlank(message = "Họ tên không được để trống") String fullName,
            @NotBlank(message = "Email không được để trống") @Email(message = "Email không đúng định dạng") String email,
            @NotBlank(message = "Số điện thoại không được để trống") String phone,
            @NotBlank(message = "Vị trí ứng tuyển không được để trống") String position,
            String message
    ) {}

    public record UpdateLeadRequest(
            String status,
            Long assignedTo,
            String careNotes,
            String deliveryStatus
    ) {}
}
