# FlowEdge


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**var_from** | **str** |  | [optional] 
**to** | **str** |  | [optional] 
**when** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.flow_edge import FlowEdge

# TODO update the JSON string below
json = "{}"
# create an instance of FlowEdge from a JSON string
flow_edge_instance = FlowEdge.from_json(json)
# print the JSON string representation of the object
print(FlowEdge.to_json())

# convert the object into a dict
flow_edge_dict = flow_edge_instance.to_dict()
# create an instance of FlowEdge from a dict
flow_edge_from_dict = FlowEdge.from_dict(flow_edge_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


