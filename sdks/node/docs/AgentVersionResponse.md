# AgentVersionResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**versionId** | **string** |  | [optional] [default to undefined]
**agentId** | **string** |  | [optional] [default to undefined]
**versionNumber** | **number** |  | [optional] [default to undefined]
**status** | **string** |  | [optional] [default to undefined]
**agentType** | **string** |  | [optional] [default to undefined]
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
**createdAt** | **string** |  | [optional] [default to undefined]
**promotedAt** | **string** |  | [optional] [default to undefined]
**promotedBy** | **string** |  | [optional] [default to undefined]
**revision** | **number** |  | [optional] [default to undefined]

## Example

```typescript
import { AgentVersionResponse } from '@holos/sdk';

const instance: AgentVersionResponse = {
    versionId,
    agentId,
    versionNumber,
    status,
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
    createdAt,
    promotedAt,
    promotedBy,
    revision,
};
```

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)
