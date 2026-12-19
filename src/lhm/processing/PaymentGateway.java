package lhm.processing;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import lhm.payment.PaymentResult;

/**
 * Stand-in for the external card / bank payment gateway.
 * In a real system this would call the provider's web API. Here it just
 * follows a few simple rules so the different scenarios can be shown:
 *   tok_declined...  -> the bank declines the card
 *   tok_slow...      -> times out on the first try, works on the retry
 *   anything else    -> authorised
 */
public class PaymentGateway {

    private String providerName;
    private String endpointUrl;
    private int nextReference = 5001;
    private Set<String> alreadyTimedOut = new HashSet<>();

    public PaymentGateway(String providerName, String endpointUrl) {
        this.providerName = providerName;
        this.endpointUrl = endpointUrl;
    }

    public PaymentResult authorise(BigDecimal amount, String cardToken) {
        if (cardToken == null || cardToken.isEmpty()) {
            return PaymentResult.declined("No card details supplied");
        }
        if (cardToken.startsWith("tok_declined")) {
            return PaymentResult.declined("Card declined by the bank");
        }
        if (cardToken.startsWith("tok_slow") && alreadyTimedOut.add(cardToken)) {
            return PaymentResult.timeout();
        }
        String ref = "TXN-" + nextReference++;
        return PaymentResult.ok(ref, amount, "Authorised by " + providerName);
    }

    public String getProviderName() { return providerName; }
    public String getEndpointUrl() { return endpointUrl; }
}
