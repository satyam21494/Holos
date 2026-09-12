# Claims Concierge Example

The graph editor's **Example** button now loads an 11-step insurance claims
sandbox with 14 routes, including five rejection/opt-out branches.

Loading asks before replacing a populated canvas, detaches the previous saved
version to prevent autosave overwrites, and prefills a new insurance agent's
name, welcome message, language, and demo variables. Create the new agent and
save the canvas as a draft to use the existing runtime preview.

## Test Conversation

The runtime advances one completed node per caller turn. Say `continue` between
completed steps; answer a requested field only after the agent asks for it.

| Prompt | Happy path | Alternate path |
| --- | --- | --- |
| Claim request | Fictional bumper damage | Any fictional description |
| Policy state | active | expired -> specialist |
| Damage | minor | injury -> stop and specialist |
| Evidence | ready | missing -> specialist |
| Survey slot | Friday 11 AM | Saturday 2 PM |
| Booking confirmation | yes | No keeps the confirmation gate closed |
| Availability | available | unavailable -> specialist |
| SMS consent | yes | no -> close without SMS preview |

Unknown choices ask again. Identity and confirmation are checked through the
existing workflow executor. Runtime preview pre-verifies the test identity;
it does not test actual OTP or identity-provider integration.

All insurer records, survey results, and message text are explicitly fictional.
There are no insurer, calendar, SMS, or transfer client calls. Workflow audit
events still use the normal audit path and sandbox-prefixed workflow keys.
Production publishing is blocked server-side until sandbox workflows are
replaced with real configured workflows. This is not a production claims agent.
