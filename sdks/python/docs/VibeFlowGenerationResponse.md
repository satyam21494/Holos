# VibeFlowGenerationResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**generation_id** | **str** |  | [optional] 
**agent_id** | **str** |  | [optional] 
**base_version_id** | **str** |  | [optional] 
**objective** | **str** |  | [optional] 
**context** | **str** |  | [optional] 
**title** | **str** |  | [optional] 
**summary** | **str** |  | [optional] 
**graph** | [**FlowGraph**](FlowGraph.md) |  | [optional] 
**tool_bindings** | **List[str]** |  | [optional] 
**safety_notes** | **List[str]** |  | [optional] 
**provider** | **str** |  | [optional] 
**status** | **str** |  | [optional] 
**created_by** | **str** |  | [optional] 
**created_at** | **datetime** |  | [optional] 
**applied_by** | **str** |  | [optional] 
**applied_version_id** | **str** |  | [optional] 
**applied_at** | **datetime** |  | [optional] 
**rejected_by** | **str** |  | [optional] 
**rejection_reason** | **str** |  | [optional] 
**rejected_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.vibe_flow_generation_response import VibeFlowGenerationResponse

# TODO update the JSON string below
json = "{}"
# create an instance of VibeFlowGenerationResponse from a JSON string
vibe_flow_generation_response_instance = VibeFlowGenerationResponse.from_json(json)
# print the JSON string representation of the object
print(VibeFlowGenerationResponse.to_json())

# convert the object into a dict
vibe_flow_generation_response_dict = vibe_flow_generation_response_instance.to_dict()
# create an instance of VibeFlowGenerationResponse from a dict
vibe_flow_generation_response_from_dict = VibeFlowGenerationResponse.from_dict(vibe_flow_generation_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


