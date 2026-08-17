# UsageComponentTotal


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**component** | **str** |  | [optional] 
**quantity** | **float** |  | [optional] 
**unit** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.usage_component_total import UsageComponentTotal

# TODO update the JSON string below
json = "{}"
# create an instance of UsageComponentTotal from a JSON string
usage_component_total_instance = UsageComponentTotal.from_json(json)
# print the JSON string representation of the object
print(UsageComponentTotal.to_json())

# convert the object into a dict
usage_component_total_dict = usage_component_total_instance.to_dict()
# create an instance of UsageComponentTotal from a dict
usage_component_total_from_dict = UsageComponentTotal.from_dict(usage_component_total_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


