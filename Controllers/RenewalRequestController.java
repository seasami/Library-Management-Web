package Controllers;

import Models.BorrowDetail;
import Models.BorrowSlip;
import Models.RenewalRequest;
import Services.BorrowingService;
import Views.RenewalRequestView;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class RenewalRequestController {
    private final BorrowingService borrowingService;
    private final RenewalRequestView renewalRequestView;

    public RenewalRequestController(
            BorrowingService borrowingService, RenewalRequestView renewalRequestView) {
        this.borrowingService =
                Objects.requireNonNull(borrowingService, "BorrowingService không được null");
        this.renewalRequestView =
                Objects.requireNonNull(renewalRequestView, "RenewalRequestView không được null");
    }

    public void requestRenewal() {
        try {
            List<BorrowDetail> activeBorrows =
                    borrowingService.getCurrentReaderActiveBorrows();
            BorrowDetail selectedBorrow =
                    renewalRequestView.selectActiveBorrow(activeBorrows);
            if (selectedBorrow == null) {
                return;
            }

            int extensionDays = renewalRequestView.readExtensionDays();
            RenewalRequest request = borrowingService.requestRenewal(
                    selectedBorrow.getCopyId(), extensionDays);
            renewalRequestView.displayRenewalResult(request);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            renewalRequestView.displayOperationFailure(
                    "Không thể tạo yêu cầu gia hạn", exception);
        }
    }

    public void displayReaderRenewalRequests() {
        try {
            List<RenewalRequest> requests =
                    borrowingService.getCurrentReaderRenewalRequests();
            renewalRequestView.displayReaderRenewalRequests(requests);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            renewalRequestView.displayOperationFailure(
                    "Không thể tải danh sách yêu cầu gia hạn", exception);
        }
    }

    public void displayReaderRenewalRequestsByTitle() {
        try {
            List<BorrowSlip> slips = borrowingService.getCurrentReaderBorrowRequests();
            String selectedTitle = renewalRequestView.selectBorrowTitle(slips);
            if (selectedTitle == null) {
                return;
            }

            Set<String> selectedSlipIds = slips.stream()
                    .filter(slip -> selectedTitle.equals(slip.getBookTitle()))
                    .map(BorrowSlip::getSlipId)
                    .collect(Collectors.toSet());
            List<RenewalRequest> requests =
                    borrowingService.getCurrentReaderRenewalRequests().stream()
                            .filter(request -> selectedSlipIds.contains(request.getSlipId()))
                            .collect(Collectors.toList());
            renewalRequestView.displayReaderRenewalRequests(selectedTitle, requests);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            renewalRequestView.displayOperationFailure(
                    "Không thể tải yêu cầu gia hạn theo tựa sách", exception);
        }
    }

    public void reviewRenewalRequest() {
        try {
            List<RenewalRequest> pendingRequests =
                    borrowingService.getPendingRenewalRequests();
            Long requestId = renewalRequestView.selectRenewalRequestId(pendingRequests);
            if (requestId == null) {
                return;
            }

            RenewalRequestView.Decision decision =
                    renewalRequestView.readDecision(requestId);
            if (decision == RenewalRequestView.Decision.APPROVE) {
                borrowingService.approveRenewalRequest(requestId);
                renewalRequestView.displayOperationSuccess(
                        "Đã duyệt yêu cầu gia hạn: " + requestId);
            } else if (decision == RenewalRequestView.Decision.REJECT) {
                borrowingService.rejectRenewalRequest(
                        requestId, renewalRequestView.readDecisionNote());
                renewalRequestView.displayOperationSuccess(
                        "Đã từ chối yêu cầu gia hạn: " + requestId);
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            renewalRequestView.displayOperationFailure(
                    "Không thể xử lý yêu cầu gia hạn", exception);
        }
    }
}
