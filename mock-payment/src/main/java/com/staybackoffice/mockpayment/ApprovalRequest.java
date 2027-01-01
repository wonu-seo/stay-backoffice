package com.staybackoffice.mockpayment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

record ApprovalRequest(@NotBlank @Size(max = 50) String bookingNumber, @Positive long amount) {
}
