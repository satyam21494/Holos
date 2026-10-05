# SupervisorRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**operator_user** | **str** |  | [optional] 
**target_user** | **str** |  | [optional] 
**message** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.supervisor_request import SupervisorRequest

# TODO update the JSON string below
json = "{}"
# create an instance of SupervisorRequest from a JSON string
supervisor_request_instance = SupervisorRequest.from_json(json)
# print the JSON string representation of the object
print(SupervisorRequest.to_json())

# convert the object into a dict
supervisor_request_dict = supervisor_request_instance.to_dict()
# create an instance of SupervisorRequest from a dict
supervisor_request_from_dict = SupervisorRequest.from_dict(supervisor_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


