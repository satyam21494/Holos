# UsageBreakdownResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**session_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**components** | [**List[UsageComponentTotal]**](UsageComponentTotal.md) |  | [optional] 

## Example

```python
from holos_sdk.models.usage_breakdown_response import UsageBreakdownResponse

# TODO update the JSON string below
json = "{}"
# create an instance of UsageBreakdownResponse from a JSON string
usage_breakdown_response_instance = UsageBreakdownResponse.from_json(json)
# print the JSON string representation of the object
print(UsageBreakdownResponse.to_json())

# convert the object into a dict
usage_breakdown_response_dict = usage_breakdown_response_instance.to_dict()
# create an instance of UsageBreakdownResponse from a dict
usage_breakdown_response_from_dict = UsageBreakdownResponse.from_dict(usage_breakdown_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


