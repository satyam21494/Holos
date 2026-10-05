# FlowTestSessionResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**test_session_id** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.flow_test_session_response import FlowTestSessionResponse

# TODO update the JSON string below
json = "{}"
# create an instance of FlowTestSessionResponse from a JSON string
flow_test_session_response_instance = FlowTestSessionResponse.from_json(json)
# print the JSON string representation of the object
print(FlowTestSessionResponse.to_json())

# convert the object into a dict
flow_test_session_response_dict = flow_test_session_response_instance.to_dict()
# create an instance of FlowTestSessionResponse from a dict
flow_test_session_response_from_dict = FlowTestSessionResponse.from_dict(flow_test_session_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


