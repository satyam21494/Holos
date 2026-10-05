# VibeFlowGenerateRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**objective** | **str** |  | 
**context** | **str** |  | [optional] 
**base_version_id** | **str** |  | [optional] 
**tool_bindings** | **List[str]** |  | [optional] 
**requested_by** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.vibe_flow_generate_request import VibeFlowGenerateRequest

# TODO update the JSON string below
json = "{}"
# create an instance of VibeFlowGenerateRequest from a JSON string
vibe_flow_generate_request_instance = VibeFlowGenerateRequest.from_json(json)
# print the JSON string representation of the object
print(VibeFlowGenerateRequest.to_json())

# convert the object into a dict
vibe_flow_generate_request_dict = vibe_flow_generate_request_instance.to_dict()
# create an instance of VibeFlowGenerateRequest from a dict
vibe_flow_generate_request_from_dict = VibeFlowGenerateRequest.from_dict(vibe_flow_generate_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


