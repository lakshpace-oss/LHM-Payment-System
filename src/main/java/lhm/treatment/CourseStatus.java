package lhm.treatment;

/** Life-cycle states of a treatment course during the payment use case. */
public enum CourseStatus {
    IN_PROGRESS, READY_FOR_PAYMENT, COST_RECORDED, PAYMENT_OUTSTANDING, PAID, CLOSED
}
