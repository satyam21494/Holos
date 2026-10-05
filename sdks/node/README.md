## @holos/sdk@0.1.0

This generator creates TypeScript/JavaScript client that utilizes [axios](https://github.com/axios/axios). The generated Node module can be used in the following environments:

Environment
* Node.js
* Webpack
* Browserify

Language level
* ES5 - you must have a Promises/A+ library installed
* ES6

Module system
* CommonJS
* ES6 module system

It can be used in both TypeScript and JavaScript. In TypeScript, the definition will be automatically resolved via `package.json`. ([Reference](https://www.typescriptlang.org/docs/handbook/declaration-files/consumption.html))

### Building

To build and compile the typescript sources to javascript use:
```
npm install
npm run build
```

### Publishing

First build the package then run `npm publish`

### Consuming

navigate to the folder of your consuming project and run one of the following commands.

_published:_

```
npm install @holos/sdk@0.1.0 --save
```

_unPublished (not recommended):_

```
npm install PATH_TO_GENERATED_PACKAGE --save
```

### Documentation for API Endpoints

All URIs are relative to *http://localhost:8080*

Class | Method | HTTP request | Description
------------ | ------------- | ------------- | -------------
*AgentControllerApi* | [**agent**](docs/AgentControllerApi.md#agent) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId} | 
*AgentControllerApi* | [**agents**](docs/AgentControllerApi.md#agents) | **GET** /api/v1/tenants/{tenantId}/agents | 
*AgentControllerApi* | [**createAgent**](docs/AgentControllerApi.md#createagent) | **POST** /api/v1/tenants/{tenantId}/agents | 
*AgentControllerApi* | [**createVersion**](docs/AgentControllerApi.md#createversion) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | 
*AgentControllerApi* | [**promote**](docs/AgentControllerApi.md#promote) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/promote | 
*AgentControllerApi* | [**publish**](docs/AgentControllerApi.md#publish) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/publish | 
*AgentControllerApi* | [**releaseHistory**](docs/AgentControllerApi.md#releasehistory) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/release-history | 
*AgentControllerApi* | [**review**](docs/AgentControllerApi.md#review) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/reviews | 
*AgentControllerApi* | [**reviews**](docs/AgentControllerApi.md#reviews) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/reviews | 
*AgentControllerApi* | [**rollback**](docs/AgentControllerApi.md#rollback) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/rollback | 
*AgentControllerApi* | [**updateDraft**](docs/AgentControllerApi.md#updatedraft) | **PUT** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId} | 
*AgentControllerApi* | [**version**](docs/AgentControllerApi.md#version) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId} | 
*AgentControllerApi* | [**versions**](docs/AgentControllerApi.md#versions) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | 
*AgentToolControllerApi* | [**list3**](docs/AgentToolControllerApi.md#list3) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/tools | 
*CallHistoryControllerApi* | [**_export**](docs/CallHistoryControllerApi.md#_export) | **GET** /api/v1/tenants/{tenantId}/calls/export | 
*CallHistoryControllerApi* | [**call**](docs/CallHistoryControllerApi.md#call) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId} | 
*CallHistoryControllerApi* | [**calls**](docs/CallHistoryControllerApi.md#calls) | **GET** /api/v1/tenants/{tenantId}/calls | 
*CallHistoryControllerApi* | [**transcript**](docs/CallHistoryControllerApi.md#transcript) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/transcript | 
*CallHistoryControllerApi* | [**usage**](docs/CallHistoryControllerApi.md#usage) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/usage | 
*CallRecordingControllerApi* | [**ingest**](docs/CallRecordingControllerApi.md#ingest) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings | 
*CallRecordingControllerApi* | [**list1**](docs/CallRecordingControllerApi.md#list1) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings | 
*CallSummaryNoteControllerApi* | [**addNote**](docs/CallSummaryNoteControllerApi.md#addnote) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/notes | 
*CallSummaryNoteControllerApi* | [**generate**](docs/CallSummaryNoteControllerApi.md#generate) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary/generate | 
*CallSummaryNoteControllerApi* | [**summary**](docs/CallSummaryNoteControllerApi.md#summary) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary | 
*CallSummaryNoteControllerApi* | [**updateSummary**](docs/CallSummaryNoteControllerApi.md#updatesummary) | **PUT** /api/v1/tenants/{tenantId}/calls/{sessionId}/summary | 
*CampaignControllerApi* | [**addContacts**](docs/CampaignControllerApi.md#addcontacts) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/contacts | 
*CampaignControllerApi* | [**create**](docs/CampaignControllerApi.md#create) | **POST** /api/v1/tenants/{tenantId}/campaigns | 
*CampaignControllerApi* | [**get1**](docs/CampaignControllerApi.md#get1) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId} | 
*CampaignControllerApi* | [**list**](docs/CampaignControllerApi.md#list) | **GET** /api/v1/tenants/{tenantId}/campaigns | 
*CampaignControllerApi* | [**pause**](docs/CampaignControllerApi.md#pause) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/pause | 
*CampaignControllerApi* | [**progress**](docs/CampaignControllerApi.md#progress) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/progress | 
*CampaignControllerApi* | [**start**](docs/CampaignControllerApi.md#start) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/start | 
*CampaignControllerApi* | [**summary1**](docs/CampaignControllerApi.md#summary1) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/summary | 
*CampaignControllerApi* | [**targets**](docs/CampaignControllerApi.md#targets) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/targets | 
*FlowTestSessionControllerApi* | [**start1**](docs/FlowTestSessionControllerApi.md#start1) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/test-sessions | 
*KnowledgeBaseControllerApi* | [**createKnowledgeBase**](docs/KnowledgeBaseControllerApi.md#createknowledgebase) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases | 
*KnowledgeBaseControllerApi* | [**enableScheduledSync**](docs/KnowledgeBaseControllerApi.md#enablescheduledsync) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/sync-schedule | 
*KnowledgeBaseControllerApi* | [**ingestText**](docs/KnowledgeBaseControllerApi.md#ingesttext) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/ingest/text | 
*KnowledgeBaseControllerApi* | [**ingestUrl**](docs/KnowledgeBaseControllerApi.md#ingesturl) | **POST** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/ingest/url | 
*KnowledgeBaseControllerApi* | [**knowledgeBase**](docs/KnowledgeBaseControllerApi.md#knowledgebase) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId} | 
*KnowledgeBaseControllerApi* | [**knowledgeBases**](docs/KnowledgeBaseControllerApi.md#knowledgebases) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases | 
*KnowledgeBaseControllerApi* | [**search**](docs/KnowledgeBaseControllerApi.md#search) | **GET** /api/v1/tenants/{tenantId}/knowledge-bases/{knowledgeBaseId}/search | 
*LiveCallControllerApi* | [**accept**](docs/LiveCallControllerApi.md#accept) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/accept | 
*LiveCallControllerApi* | [**liveCall**](docs/LiveCallControllerApi.md#livecall) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/live | 
*LiveCallControllerApi* | [**liveCalls**](docs/LiveCallControllerApi.md#livecalls) | **GET** /api/v1/tenants/{tenantId}/calls/live | 
*LiveCallControllerApi* | [**resume**](docs/LiveCallControllerApi.md#resume) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/resume | 
*LiveCallControllerApi* | [**stream**](docs/LiveCallControllerApi.md#stream) | **GET** /api/v1/tenants/{tenantId}/calls/stream | 
*LiveCallControllerApi* | [**takeover**](docs/LiveCallControllerApi.md#takeover) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/takeover | 
*LiveCallControllerApi* | [**transfer**](docs/LiveCallControllerApi.md#transfer) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/transfer | 
*SessionMetadataControllerApi* | [**get**](docs/SessionMetadataControllerApi.md#get) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/metadata | 
*SessionMetadataControllerApi* | [**upsert**](docs/SessionMetadataControllerApi.md#upsert) | **PUT** /api/v1/tenants/{tenantId}/calls/{sessionId}/metadata | 
*TransferOperationsControllerApi* | [**actions**](docs/TransferOperationsControllerApi.md#actions) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/actions | 
*TransferOperationsControllerApi* | [**coaching**](docs/TransferOperationsControllerApi.md#coaching) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/coaching | 
*TransferOperationsControllerApi* | [**transfer1**](docs/TransferOperationsControllerApi.md#transfer1) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/transfer | 
*TransferOperationsControllerApi* | [**whisper**](docs/TransferOperationsControllerApi.md#whisper) | **POST** /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/whisper | 
*VibeFlowStudioControllerApi* | [**apply**](docs/VibeFlowStudioControllerApi.md#apply) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/apply | 
*VibeFlowStudioControllerApi* | [**generate1**](docs/VibeFlowStudioControllerApi.md#generate1) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations | 
*VibeFlowStudioControllerApi* | [**get2**](docs/VibeFlowStudioControllerApi.md#get2) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId} | 
*VibeFlowStudioControllerApi* | [**list2**](docs/VibeFlowStudioControllerApi.md#list2) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations | 
*VibeFlowStudioControllerApi* | [**reject**](docs/VibeFlowStudioControllerApi.md#reject) | **POST** /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/reject | 


### Documentation For Models

 - [AgentDefinitionCreateRequest](docs/AgentDefinitionCreateRequest.md)
 - [AgentDefinitionResponse](docs/AgentDefinitionResponse.md)
 - [AgentToolResponse](docs/AgentToolResponse.md)
 - [AgentVersionCreateRequest](docs/AgentVersionCreateRequest.md)
 - [AgentVersionPromoteRequest](docs/AgentVersionPromoteRequest.md)
 - [AgentVersionPublishRequest](docs/AgentVersionPublishRequest.md)
 - [AgentVersionResponse](docs/AgentVersionResponse.md)
 - [AgentVersionUpdateRequest](docs/AgentVersionUpdateRequest.md)
 - [CallListPageResponse](docs/CallListPageResponse.md)
 - [CallListRowResponse](docs/CallListRowResponse.md)
 - [CallRecordingMetadata](docs/CallRecordingMetadata.md)
 - [CallSummaryNote](docs/CallSummaryNote.md)
 - [CampaignConversionSummary](docs/CampaignConversionSummary.md)
 - [CampaignProgress](docs/CampaignProgress.md)
 - [CampaignResponse](docs/CampaignResponse.md)
 - [CampaignTargetResponse](docs/CampaignTargetResponse.md)
 - [ContactTargetRequest](docs/ContactTargetRequest.md)
 - [CreateCampaignRequest](docs/CreateCampaignRequest.md)
 - [EnableScheduledSyncRequest](docs/EnableScheduledSyncRequest.md)
 - [EventResponse](docs/EventResponse.md)
 - [FlowEdge](docs/FlowEdge.md)
 - [FlowGraph](docs/FlowGraph.md)
 - [FlowNode](docs/FlowNode.md)
 - [FlowTestSessionResponse](docs/FlowTestSessionResponse.md)
 - [IngestTextRequest](docs/IngestTextRequest.md)
 - [IngestUrlRequest](docs/IngestUrlRequest.md)
 - [KnowledgeBaseChunkResponse](docs/KnowledgeBaseChunkResponse.md)
 - [KnowledgeBaseCreateRequest](docs/KnowledgeBaseCreateRequest.md)
 - [KnowledgeBaseResponse](docs/KnowledgeBaseResponse.md)
 - [KnowledgeBaseSearchResultResponse](docs/KnowledgeBaseSearchResultResponse.md)
 - [LiveCallView](docs/LiveCallView.md)
 - [LiveToolCall](docs/LiveToolCall.md)
 - [MetadataRequest](docs/MetadataRequest.md)
 - [MetadataResponse](docs/MetadataResponse.md)
 - [RecordingCallback](docs/RecordingCallback.md)
 - [ReleaseHistoryResponse](docs/ReleaseHistoryResponse.md)
 - [ReviewRequest](docs/ReviewRequest.md)
 - [ReviewResponse](docs/ReviewResponse.md)
 - [ReviewStatusResponse](docs/ReviewStatusResponse.md)
 - [RollbackRequest](docs/RollbackRequest.md)
 - [RollbackResponse](docs/RollbackResponse.md)
 - [RollbackTarget](docs/RollbackTarget.md)
 - [SseEmitter](docs/SseEmitter.md)
 - [SummaryRequest](docs/SummaryRequest.md)
 - [SupervisorAction](docs/SupervisorAction.md)
 - [SupervisorRequest](docs/SupervisorRequest.md)
 - [TranscriptEntryResponse](docs/TranscriptEntryResponse.md)
 - [TranscriptResponse](docs/TranscriptResponse.md)
 - [TransferRequest](docs/TransferRequest.md)
 - [TransferResponse](docs/TransferResponse.md)
 - [UsageBreakdownResponse](docs/UsageBreakdownResponse.md)
 - [UsageComponentTotal](docs/UsageComponentTotal.md)
 - [VibeFlowApplyRequest](docs/VibeFlowApplyRequest.md)
 - [VibeFlowApplyResponse](docs/VibeFlowApplyResponse.md)
 - [VibeFlowGenerateRequest](docs/VibeFlowGenerateRequest.md)
 - [VibeFlowGenerationResponse](docs/VibeFlowGenerationResponse.md)
 - [VibeFlowRejectRequest](docs/VibeFlowRejectRequest.md)


<a id="documentation-for-authorization"></a>
## Documentation For Authorization


Authentication schemes defined for the API:
<a id="basicAuth"></a>
### basicAuth

- **Type**: HTTP basic authentication

