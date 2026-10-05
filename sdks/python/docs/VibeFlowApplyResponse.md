# VibeFlowApplyResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**generation** | [**VibeFlowGenerationResponse**](VibeFlowGenerationResponse.md) |  | [optional] 
**version** | [**AgentVersionResponse**](AgentVersionResponse.md) |  | [optional] 

## Example

```python
from holos_sdk.models.vibe_flow_apply_response import VibeFlowApplyResponse

# TODO update the JSON string below
json = "{}"
# create an instance of VibeFlowApplyResponse from a JSON string
vibe_flow_apply_response_instance = VibeFlowApplyResponse.from_json(json)
# print the JSON string representation of the object
print(VibeFlowApplyResponse.to_json())

# convert the object into a dict
vibe_flow_apply_response_dict = vibe_flow_apply_response_instance.to_dict()
# create an instance of VibeFlowApplyResponse from a dict
vibe_flow_apply_response_from_dict = VibeFlowApplyResponse.from_dict(vibe_flow_apply_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


