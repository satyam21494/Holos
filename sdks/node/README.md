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
*AgentControllerApi* | [**version**](docs/AgentControllerApi.md#version) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId} | 
*AgentControllerApi* | [**versions**](docs/AgentControllerApi.md#versions) | **GET** /api/v1/tenants/{tenantId}/agents/{agentId}/versions | 
*CallHistoryControllerApi* | [**call**](docs/CallHistoryControllerApi.md#call) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId} | 
*CallHistoryControllerApi* | [**calls**](docs/CallHistoryControllerApi.md#calls) | **GET** /api/v1/tenants/{tenantId}/calls | 
*CallHistoryControllerApi* | [**transcript**](docs/CallHistoryControllerApi.md#transcript) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/transcript | 
*CallHistoryControllerApi* | [**usage**](docs/CallHistoryControllerApi.md#usage) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/usage | 
*CampaignControllerApi* | [**create**](docs/CampaignControllerApi.md#create) | **POST** /api/v1/tenants/{tenantId}/campaigns | 
*CampaignControllerApi* | [**get**](docs/CampaignControllerApi.md#get) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId} | 
*CampaignControllerApi* | [**pause**](docs/CampaignControllerApi.md#pause) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/pause | 
*CampaignControllerApi* | [**start**](docs/CampaignControllerApi.md#start) | **POST** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/start | 
*CampaignControllerApi* | [**summary**](docs/CampaignControllerApi.md#summary) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/summary | 
*CampaignControllerApi* | [**targets**](docs/CampaignControllerApi.md#targets) | **GET** /api/v1/tenants/{tenantId}/campaigns/{campaignId}/targets | 
*LiveCallControllerApi* | [**liveCall**](docs/LiveCallControllerApi.md#livecall) | **GET** /api/v1/tenants/{tenantId}/calls/{sessionId}/live | 


### Documentation For Models

 - [AgentDefinitionCreateRequest](docs/AgentDefinitionCreateRequest.md)
 - [AgentDefinitionResponse](docs/AgentDefinitionResponse.md)
 - [AgentVersionCreateRequest](docs/AgentVersionCreateRequest.md)
 - [AgentVersionPromoteRequest](docs/AgentVersionPromoteRequest.md)
 - [AgentVersionResponse](docs/AgentVersionResponse.md)
 - [CallListPageResponse](docs/CallListPageResponse.md)
 - [CallListRowResponse](docs/CallListRowResponse.md)
 - [CampaignConversionSummary](docs/CampaignConversionSummary.md)
 - [CampaignResponse](docs/CampaignResponse.md)
 - [CampaignTargetResponse](docs/CampaignTargetResponse.md)
 - [CreateCampaignRequest](docs/CreateCampaignRequest.md)
 - [FlowEdge](docs/FlowEdge.md)
 - [FlowGraph](docs/FlowGraph.md)
 - [FlowNode](docs/FlowNode.md)
 - [LiveCallView](docs/LiveCallView.md)
 - [TranscriptEntryResponse](docs/TranscriptEntryResponse.md)
 - [TranscriptResponse](docs/TranscriptResponse.md)
 - [UsageBreakdownResponse](docs/UsageBreakdownResponse.md)
 - [UsageComponentTotal](docs/UsageComponentTotal.md)


<a id="documentation-for-authorization"></a>
## Documentation For Authorization


Authentication schemes defined for the API:
<a id="basicAuth"></a>
### basicAuth

- **Type**: HTTP basic authentication

