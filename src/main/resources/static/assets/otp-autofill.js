/**
 * Optional Web OTP helper for a secure browser verification field.
 * The server still verifies the code; this only improves input ergonomics where the browser supports it.
 */
export async function listenForOtp(signal) {
  if (!window.isSecureContext || !("OTPCredential" in window) || !navigator.credentials?.get) return null;
  try {
    const credential = await navigator.credentials.get({ otp: { transport: ["sms"] }, signal });
    return credential?.code ?? null;
  } catch (error) {
    if (error?.name !== "AbortError") console.debug("Web OTP autofill unavailable", error);
    return null;
  }
}
