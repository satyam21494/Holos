# VibeFlowRejectRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**rejected_by** | **str** |  | [optional] 
**reason** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.vibe_flow_reject_request import VibeFlowRejectRequest

# TODO update the JSON string below
json = "{}"
# create an instance of VibeFlowRejectRequest from a JSON string
vibe_flow_reject_request_instance = VibeFlowRejectRequest.from_json(json)
# print the JSON string representation of the object
print(VibeFlowRejectRequest.to_json())

# convert the object into a dict
vibe_flow_reject_request_dict = vibe_flow_reject_request_instance.to_dict()
# create an instance of VibeFlowRejectRequest from a dict
vibe_flow_reject_request_from_dict = VibeFlowRejectRequest.from_dict(vibe_flow_reject_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


