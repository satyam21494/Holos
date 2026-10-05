# AgentVersionCreateRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**agentType** | **string** |  | [default to undefined]
**promptText** | **string** |  | [optional] [default to undefined]
**graph** | [**FlowGraph**](FlowGraph.md) |  | [optional] [default to undefined]
**voiceId** | **string** |  | [optional] [default to undefined]
**languageCode** | **string** |  | [optional] [default to undefined]
**llmModel** | **string** |  | [optional] [default to undefined]
**welcomeMessage** | **string** |  | [optional] [default to undefined]
**whoSpeaksFirst** | **string** |  | [optional] [default to undefined]
**pauseBeforeSpeakingMs** | **number** |  | [optional] [default to undefined]
**interruptionSensitivity** | **number** |  | [optional] [default to undefined]
**reminderIntervalSeconds** | **number** |  | [optional] [default to undefined]
**reminderCount** | **number** |  | [optional] [default to undefined]
**voicemailDetectionEnabled** | **boolean** |  | [optional] [default to undefined]
**ivrHangupEnabled** | **boolean** |  | [optional] [default to undefined]
**dataRetentionPolicy** | **string** |  | [optional] [default to undefined]
**piiHandling** | **string** |  | [optional] [default to undefined]
**dynamicVariables** | **{ [key: string]: string; }** |  | [optional] [default to undefined]
**toolBindings** | **Array&lt;string&gt;** |  | [optional] [default to undefined]

## Example

```typescript
import { AgentVersionCreateRequest } from '@holos/sdk';

const instance: AgentVersionCreateRequest = {
    agentType,
    promptText,
    graph,
    voiceId,
    languageCode,
    llmModel,
    welcomeMessage,
    whoSpeaksFirst,
    pauseBeforeSpeakingMs,
    interruptionSensitivity,
    reminderIntervalSeconds,
    reminderCount,
    voicemailDetectionEnabled,
    ivrHangupEnabled,
    dataRetentionPolicy,
    piiHandling,
    dynamicVariables,
    toolBindings,
};
```

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)
