/* Razorpay Standard Checkout demo — create-order -> checkout.js modal -> verify-signature,
   exactly the three-step flow CheckoutController/CheckoutService implement server-side. Vanilla
   JS, no build-time env substitution needed: the create-order response already carries the public
   key_id (see CreateCheckoutOrderResponse's own javadoc for why). */

const amountInput = document.querySelector("#amount");
const payButton = document.querySelector("#pay");
const status = document.querySelector("#status");

function setStatus(message, state) {
  status.textContent = message;
  if (state) {
    status.setAttribute("data-state", state);
  } else {
    status.removeAttribute("data-state");
  }
}

async function createOrder(amountPaise) {
  const response = await fetch("/api/v1/checkout/orders", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ amountPaise, currency: "INR" })
  });
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.message || `Order creation failed (HTTP ${response.status})`);
  }
  return response.json();
}

async function verifyPayment(payload) {
  const response = await fetch("/api/v1/checkout/orders/verify", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  const body = await response.json().catch(() => ({}));
  return response.ok && body.verified === true;
}

payButton.addEventListener("click", async () => {
  const rupees = Number(amountInput.value);
  if (!Number.isFinite(rupees) || rupees <= 0) {
    setStatus("Enter a valid amount.", "error");
    return;
  }
  const amountPaise = Math.round(rupees * 100);
  if (amountPaise < 100) {
    setStatus("Minimum amount is ₹1 (100 paise).", "error");
    return;
  }

  payButton.disabled = true;
  setStatus("Creating order…");

  let order;
  try {
    order = await createOrder(amountPaise);
  } catch (err) {
    setStatus(err.message || "Could not create order.", "error");
    payButton.disabled = false;
    return;
  }

  const checkout = new window.Razorpay({
    key: order.keyId,
    order_id: order.orderId,
    amount: order.amountPaise,
    currency: order.currency,
    name: "Holos",
    description: "Checkout demo payment",
    handler: async (response) => {
      setStatus("Verifying payment…");
      try {
        const verified = await verifyPayment({
          razorpayOrderId: response.razorpay_order_id,
          razorpayPaymentId: response.razorpay_payment_id,
          razorpaySignature: response.razorpay_signature
        });
        setStatus(verified ? "Payment verified." : "Payment could not be verified.", verified ? "success" : "error");
      } catch {
        setStatus("Payment succeeded but verification failed to reach the server.", "error");
      } finally {
        payButton.disabled = false;
      }
    },
    modal: {
      // Fires when the customer closes the modal without completing payment -- not an error, a
      // real, common, non-exceptional outcome that still needs its own status message.
      ondismiss: () => {
        setStatus("Payment cancelled.");
        payButton.disabled = false;
      }
    }
  });

  checkout.on("payment.failed", (response) => {
    setStatus(response.error?.description || "Payment failed.", "error");
    payButton.disabled = false;
  });

  setStatus("Opening checkout…");
  checkout.open();
});
