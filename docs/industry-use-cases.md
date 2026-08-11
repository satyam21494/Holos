# Industry Use Cases

At least 50 voice-agent use cases per solution vertical, grouped by workflow theme. These map onto the existing industry modules in `com.bankvoiceagent.industry.*` and the shared `IntentClassifier` → `PolicyGuardrailService` → `WorkflowToolRouter` pipeline. Items marked with an existing workflow class are already implemented; the rest are candidate scope for that module's controller/service.

---

## Financial Services

**Account & balances**
1. Check account balance
2. Check available vs. current balance
3. Mini statement / last N transactions
4. Full statement request (email/post)
5. Check pending/hold transactions
6. Interest earned inquiry
7. Account type/product details
8. Check linked accounts summary
9. Multi-account balance summary
10. Foreign currency account balance

**Cards**
11. Block a lost/stolen card
12. Unblock a card
13. Report card fraud/unauthorized transaction
14. Request card replacement
15. Activate a new card
16. Set/change card PIN
17. Increase/decrease card limit
18. Enable/disable international usage
19. Enable/disable contactless/online transactions
20. Check card delivery status

**Loans & EMI**
21. Check loan outstanding balance
22. Check next EMI due date and amount
23. EMI payment via phone
24. Loan foreclosure/prepayment inquiry
25. Loan statement request
26. Interest rate inquiry
27. Loan application status check
28. New loan eligibility inquiry
29. EMI missed-payment consequences explanation
30. Loan restructuring request (routed to human)

**Payments & transfers**
31. Fund transfer status inquiry
32. Failed transaction inquiry/reversal status
33. Standing instruction setup/cancellation
34. Bill pay via linked account
35. Cheque book request
36. Cheque status inquiry
37. Stop cheque payment request

**Fraud, disputes & risk**
38. Report suspected fraud
39. Dispute a transaction
40. Freeze account temporarily
41. Report phishing/scam call received
42. Chargeback status inquiry

**Servicing & branch**
43. Nearest branch/ATM locator
44. Branch working hours inquiry
45. Book branch appointment
46. Update contact details (phone/email/address)
47. KYC document update
48. Nominee update request
49. Request account closure
50. Interest rate/FD rate inquiry
51. Fixed deposit booking/renewal
52. Locker service inquiry
53. Complaint status tracking
54. Escalate to human relationship manager

---

## Consumer Services

**Booking & scheduling**
1. Book a new service appointment
2. Reschedule an existing appointment
3. Cancel an appointment
4. Same-day/emergency service request
5. Recurring service subscription setup
6. Check technician availability by date
7. Request a specific technician
8. Confirm appointment via callback

**Dispatch & job tracking**
9. Check technician ETA
10. Live technician location/tracking
11. Job status update (in progress/complete)
12. Notify of technician delay
13. Reassign job to another technician
14. Request job completion confirmation
15. Request before/after photos of work

**Payments**
16. Pay invoice over the phone
17. Request itemized invoice
18. Dispute a charge
19. Apply a discount/promo code
20. Set up installment payment plan
21. Refund request for cancelled service

**Quotes & estimates**
22. Request a service quote
23. Compare quote options (basic/premium)
24. Approve a quote to proceed
25. Follow up on pending quote

**Service history & records**
26. View past service history
27. Request warranty details on prior work
28. File a warranty claim
29. Request maintenance reminder scheduling

**Customer support**
30. General service inquiry (what's included)
31. Service area coverage check
32. Missed-call callback request
33. File a complaint about service quality
34. Escalate unresolved issue to human
35. Request a manager callback

**Account management**
36. Update contact/address details
37. Update preferred contact method
38. Cancel a subscription/membership
39. Pause a recurring service
40. Add/remove a property on the account

**Emergency/urgent**
41. Report an emergency (leak, lockout, outage-adjacent)
42. Request priority dispatch
43. Check emergency service surcharge

**Feedback**
44. Leave a service rating
45. Provide feedback on technician
46. Request a re-service if unsatisfied

**Marketing/retention**
47. Inquire about seasonal promotions
48. Referral program inquiry
49. Loyalty points balance check
50. Opt out of marketing calls
51. Renew annual service contract
52. Inquire about new service offerings

---

## Healthcare

**Appointments**
1. Schedule a new appointment
2. Reschedule an appointment
3. Cancel an appointment
4. Same-day/urgent appointment request
5. Check next available slot with a provider
6. Book a follow-up visit
7. Book a telehealth/video visit
8. Confirm appointment via callback/reminder

**Provider & network**
9. Find a provider by specialty
10. Check if a provider is in-network
11. Get provider's clinic address/hours
12. Request a second opinion referral
13. Check provider's current availability

**Prescriptions**
14. Request a prescription refill
15. Check refill status
16. Ask about prescription delivery timing
17. Report a missing/incorrect prescription
18. Request prior-authorization status for medication

**Billing & insurance**
19. Check outstanding bill balance
20. Pay a medical bill over the phone
21. Set up a payment plan
22. Insurance coverage inquiry
23. Explain an Explanation of Benefits (EOB)
24. Insurance card update
25. Claim status inquiry
26. Dispute a billing charge

**Intake & pre-visit**
27. Pre-visit symptom intake (non-diagnostic)
28. Insurance verification before visit
29. Update demographic/contact info
30. Update emergency contact
31. Consent form completion reminder

**Test results & records**
32. Check if lab results are ready
33. Request medical records be sent
34. Request records transfer to another provider
35. Ask when results will be available

**Care navigation**
36. Ask what type of care is appropriate (routed, non-diagnostic)
37. Nearest urgent care/ER locator
38. Post-discharge follow-up scheduling
39. Chronic condition check-in reminder call
40. Medication adherence reminder call

**Escalations**
41. Escalate urgent symptom report to a nurse line
42. Escalate to on-call physician
43. Emergency redirect (911/local emergency instruction)

**Administrative**
44. Update primary care physician on file
45. Request interpreter/language accommodation
46. Request accessibility accommodation
47. Cancel/transfer to a different clinic location
48. Ask about visitor policy
49. COVID/flu vaccine appointment booking
50. General facility hours/location inquiry
51. File a patient complaint
52. HIPAA-compliant caller identity verification

---

## Hotels

**Reservations**
1. Book a new room reservation
2. Modify reservation dates
3. Cancel a reservation
4. Check reservation status/confirmation
5. Upgrade room type
6. Add extra guest to reservation
7. Group/block booking inquiry
8. Corporate rate booking

**Pre-arrival**
9. Request early check-in
10. Request late checkout
11. Add special requests (crib, allergies, floor preference)
12. Airport transfer/shuttle booking
13. Confirm arrival time

**In-stay guest services**
14. Housekeeping request
15. Room service order
16. Wake-up call scheduling
17. Extra towels/amenities request
18. Report a maintenance issue in room
19. Request room change
20. Do-not-disturb toggle
21. Restaurant reservation within hotel
22. Spa/gym booking
23. Concierge recommendation request
24. Local transportation booking (taxi/car)

**Amenities & facility info**
25. Pool/gym hours inquiry
26. Wi-Fi access help
27. Parking availability and rates
28. Pet policy inquiry
29. Business center availability

**Billing & folio**
30. Check current folio balance
31. Dispute a charge on folio
32. Split billing request
33. Request invoice/receipt
34. Add incidentals to a different payment method

**Loyalty**
35. Loyalty points balance check
36. Redeem loyalty points
37. Loyalty tier status inquiry
38. Enroll in loyalty program

**Post-stay**
39. Report lost item
40. Leave a stay review/feedback
41. Dispute post-stay charge
42. Request duplicate receipt

**Group/event**
43. Event/banquet space inquiry
44. Wedding block booking inquiry
45. Conference room booking

**Cancellation/policy**
46. Cancellation policy inquiry
47. Refund status inquiry
48. No-show fee dispute
49. Travel insurance/flexible-date inquiry

**Escalations**
50. Escalate a complaint to duty manager
51. Emergency assistance request
52. Accessibility accommodation request

---

## Insurance

**Claims**
1. First notice of loss (FNOL) intake
2. Check claim status
3. Upload/submit supporting documents (routed to portal)
4. Claim adjuster contact request
5. Estimate timeline for claim resolution
6. Dispute a claim decision
7. Reopen a closed claim
8. Report a new accident/incident

**Policy & coverage**
9. Explain what's covered under a policy
10. Check policy limits/deductible
11. Request proof of insurance/ID card
12. Add a rider/endorsement
13. Remove a rider/endorsement
14. Update beneficiary information
15. Add a dependent to policy
16. Remove a dependent from policy

**Premiums & billing**
17. Check premium amount due
18. Pay premium over the phone
19. Set up autopay
20. Change payment date
21. Payment plan/installment setup
22. Late payment/grace period inquiry
23. Refund inquiry for overpayment

**Renewal**
24. Renewal date inquiry
25. Renew policy
26. Compare renewal premium vs. last year
27. Cancel auto-renewal
28. Switch coverage tier at renewal

**Policy changes**
29. Update address on policy
30. Update vehicle details (auto insurance)
31. Add/remove a vehicle
32. Add/remove a driver
33. Change coverage amount
34. Update home details (home insurance)

**Quotes & new business**
35. Request a new policy quote
36. Bundle policy discount inquiry
37. Compare coverage options
38. Convert a quote to a policy

**Cancellation**
39. Cancel a policy
40. Cancellation fee/refund inquiry
41. Reinstate a lapsed policy

**Support & escalation**
42. Speak with an agent (human handoff)
43. File a complaint about claim handling
44. Escalate a denied claim
45. Report suspected insurance fraud

**Life/health-specific**
46. Life insurance payout inquiry
47. Health insurance network provider lookup
48. Pre-authorization status for procedure
49. Explanation of benefits walkthrough

**Miscellaneous**
50. Document request (policy declarations page)
51. Update communication preferences
52. Identity verification for high-risk account changes

---

## Restaurants

**Reservations**
1. Book a table reservation
2. Modify reservation time/party size
3. Cancel a reservation
4. Join a waitlist
5. Check current wait time
6. Large party/private room booking
7. Special occasion note (birthday, anniversary)

**Ordering**
8. Place a pickup order
9. Place a delivery order
10. Modify an order before confirmation
11. Cancel an order
12. Repeat a previous order
13. Ask about menu items/ingredients
14. Ask about allergen information
15. Customize an order (substitutions)
16. Apply a promo code/coupon
17. Order for a specific pickup time

**Delivery**
18. Check delivery order status
19. Delivery ETA inquiry
20. Report a late delivery
21. Report a missing/wrong item
22. Request a redelivery
23. Change delivery address before dispatch

**Catering & events**
24. Catering quote request
25. Catering order booking
26. Event menu customization inquiry
27. Corporate order/bulk order booking

**Payments**
28. Pay bill over the phone
29. Split bill inquiry
30. Dispute a charge
31. Request a receipt
32. Refund request for order issue

**Guest care**
33. Complaint about food quality
34. Complaint about service
35. Report a billing error
36. Request manager callback
37. Provide general feedback/rating

**Loyalty & marketing**
38. Loyalty points balance check
39. Redeem loyalty reward
40. Inquire about current promotions
41. Sign up for loyalty program
42. Opt out of marketing calls

**Hours & location**
43. Check restaurant hours
44. Check location/directions
45. Check parking availability
46. Ask if a specific location is open now
47. Multi-location availability check

**Dietary/accessibility**
48. Vegan/vegetarian/gluten-free menu inquiry
49. Request accessible seating
50. Ask about kids' menu options

**Escalations**
51. Escalate food-safety concern
52. Escalate unresolved complaint to human

---

## Retail

**Orders**
1. Check order status
2. Track a shipment
3. Modify an order before shipping
4. Cancel an order
5. Reorder a past purchase
6. Place a new order via phone
7. Check estimated delivery date
8. Combine/split shipments inquiry

**Returns & exchanges**
9. Initiate a return
10. Initiate an exchange
11. Check return status
12. Print/request a return label
13. Check refund status
14. Dispute a refund amount
15. Extended return window inquiry (holiday policy)

**Product support**
16. Check product availability (online)
17. Check product availability (in-store)
18. Product specification inquiry
19. Compare two products
20. Compatibility/sizing inquiry
21. Warranty coverage inquiry
22. File a warranty claim
23. Report a defective product
24. Request replacement parts

**Payments & billing**
25. Check payment status
26. Update payment method on file
27. Dispute a charge
28. Gift card balance inquiry
29. Apply store credit
30. Installment/BNPL plan inquiry

**Delivery & fulfillment**
31. Reschedule a delivery
32. Change delivery address
33. Report a missing package
34. Report a damaged item on arrival
35. Curbside/in-store pickup status
36. Request delivery instructions update

**Account & loyalty**
37. Loyalty points balance check
38. Redeem loyalty points
39. Update account contact details
40. Password reset (routed)
41. Membership tier inquiry
42. Subscription/auto-replenish management

**Store info**
43. Store hours inquiry
44. Store location/directions
45. Check in-store stock at nearest location
46. In-store event/promotion inquiry

**Promotions**
47. Apply a promo code
48. Ask about current sale/discount
49. Price match inquiry
50. Ask about upcoming restock

**Escalations**
51. Escalate unresolved order issue to human
52. File a complaint about product/service
53. Report suspected fraud on account

---

## Telecom

**Plans**
1. Check current plan details
2. Change/upgrade plan
3. Downgrade plan
4. Compare available plans
5. Add-on data pack purchase
6. Roaming pack activation
7. Family/shared plan management
8. Plan renewal reminder handling

**Billing**
9. Check current bill amount
10. Pay bill over the phone
11. Explain bill line items
12. Dispute a bill charge
13. Set up autopay
14. Request duplicate bill/invoice
15. Payment plan/deferred payment setup
16. Late fee waiver request

**Outages & network**
17. Report a service outage
18. Check outage status by location
19. Check estimated restoration time
20. Report a specific network issue (no signal, slow data)
21. Report dropped-call issues
22. Check network coverage in an area

**SIM & device**
23. SIM activation
24. SIM swap/replacement request
25. eSIM provisioning request
26. Device unlock request
27. Number port-in status check
28. Number port-out request
29. New connection/line activation
30. Device upgrade eligibility check

**Technical support**
31. Router/modem reset guidance
32. Wi-Fi troubleshooting walkthrough
33. Internet speed complaint
34. Voicemail setup help
35. APN/network settings guidance
36. App/portal login issue (routed)

**Account management**
37. Update contact/billing address
38. Add/remove a line on account
39. Suspend a line temporarily
40. Reactivate a suspended line
41. Close an account/cancel service
42. Retention offer inquiry on cancellation

**Value-added services**
43. Caller ID/VAS subscription management
44. International calling rate inquiry
45. Content subscription (bundled OTA) management
46. Parental control setup inquiry

**Fraud & security**
47. Report unauthorized SIM swap
48. Report suspicious charges
49. Report a scam/spam call pattern
50. Two-factor/security PIN reset

**Escalations**
51. Escalate unresolved technical issue to human
52. Escalate billing dispute to human
53. File a formal complaint (regulatory-linked)

---

## Utilities

**Outages**
1. Report a power/gas/water outage
2. Check outage status by address
3. Check estimated restoration time
4. Report a downed line/safety hazard
5. Subscribe to outage alerts for an address
6. Report flickering/intermittent service

**Meter & usage**
7. Submit a meter reading
8. Request a meter reading visit
9. Check current usage/consumption
10. Compare usage vs. previous month
11. Report a suspected meter malfunction
12. Request a smart meter installation
13. Usage spike explanation inquiry

**Billing**
14. Check current bill balance
15. Pay a bill over the phone
16. Explain bill line items/rate structure
17. Dispute a bill charge
18. Set up a payment plan
19. Enroll in autopay
20. Enroll in budget/levelized billing
21. Request duplicate bill/invoice
22. Late fee/disconnection notice inquiry
23. Apply for low-income/assistance program

**Service requests**
24. Start new service (move-in)
25. Stop service (move-out)
26. Transfer service to a new address
27. Schedule a service connection appointment
28. Schedule a disconnection appointment
29. Request service line inspection
30. Report a gas leak (urgent/emergency routed)
31. Report water leak/pressure issue
32. Request a technician visit
33. Check technician appointment window
34. Reschedule a scheduled appointment

**Account management**
35. Update contact/mailing address
36. Add/remove an authorized user on account
37. Update bank/payment details on file
38. Request account closure
39. Request final bill after move-out
40. Deposit/refund inquiry on new account

**Field work / dispatch**
41. Check dispatch status for a reported issue
42. Request priority/emergency dispatch
43. Confirm technician arrival window
44. Report technician no-show

**Sustainability / programs**
45. Enroll in renewable energy program
46. Solar interconnection inquiry
47. Energy efficiency rebate inquiry
48. Request an energy audit

**Safety & compliance**
49. Report a suspected illegal connection/theft
50. Safety inspection scheduling
51. Report a downed pole or exposed wiring (emergency routed)

**Escalations**
52. Escalate unresolved billing dispute to human
53. Escalate a safety-critical report immediately
54. File a formal service complaint

---

## Cross-industry patterns

Every list above shares a common backbone that should live in the shared orchestration layer rather than being duplicated per module:

- **Identity/verification gate** before any account-specific action (`CustomerAuthenticationService`, `StepUpAuthenticationPolicy`)
- **Emergency/safety short-circuit** (gas leak, downed wire, medical emergency) that bypasses normal intent routing and escalates immediately
- **Human handoff** on low confidence, explicit request, or policy trigger (`PolicyGuardrailService`)
- **Transcript redaction** for any PII/payment data captured mid-call (`TranscriptRedactor`)
- **Payment collection** as a reusable tool across financial services, insurance, telecom, utilities, retail, restaurants
- **Appointment/dispatch scheduling** as a reusable tool across consumer services, healthcare, hotels, utilities, telecom
