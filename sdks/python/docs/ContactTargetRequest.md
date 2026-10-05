# ContactTargetRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**contact_ids** | **List[str]** |  | [optional] 

## Example

```python
from holos_sdk.models.contact_target_request import ContactTargetRequest

# TODO update the JSON string below
json = "{}"
# create an instance of ContactTargetRequest from a JSON string
contact_target_request_instance = ContactTargetRequest.from_json(json)
# print the JSON string representation of the object
print(ContactTargetRequest.to_json())

# convert the object into a dict
contact_target_request_dict = contact_target_request_instance.to_dict()
# create an instance of ContactTargetRequest from a dict
contact_target_request_from_dict = ContactTargetRequest.from_dict(contact_target_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


