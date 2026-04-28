package io.temporaleats.common.nexus;

import io.nexusrpc.Operation;
import io.nexusrpc.Service;
import io.temporaleats.common.model.PaymentRequest;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.model.RefundRequest;

/**
 * Nexus service contract between the {@code orders} namespace (caller) and
 * the {@code payments} namespace (handler).
 *
 * <p>IMPORTANT: @Operation methods in the service interface declare the
 * <b>Nexus operation's wire signature</b> — input parameter in, result type
 * out. They do NOT return {@code OperationHandler}; that type is only used
 * as the return type of the matching @OperationImpl methods in the handler
 * class (see PaymentNexusServiceImpl in the payment-service module).
 *
 * <p>From a caller workflow, you simply call:
 * <pre>{@code
 *   PaymentResult r = paymentsStub.charge(paymentRequest);
 * }</pre>
 */
@Service(name = "payment-service")
public interface PaymentNexusService {

    @Operation
    PaymentResult charge(PaymentRequest request);

    @Operation
    PaymentResult refund(RefundRequest request);
}