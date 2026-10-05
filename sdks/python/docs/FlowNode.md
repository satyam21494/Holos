# FlowNode


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**id** | **str** |  | [optional] 
**phase** | **str** |  | [optional] 
**workflow_key** | **str** |  | [optional] 
**tool_name** | **str** |  | [optional] 
**x** | **float** |  | [optional] 
**y** | **float** |  | [optional] 
**label** | **str** |  | [optional] 
**success_message** | **str** |  | [optional] 
**failure_message** | **str** |  | [optional] 
**tool_node** | **bool** |  | [optional] [readonly] 

## Example

```python
from holos_sdk.models.flow_node import FlowNode

# TODO update the JSON string below
json = "{}"
# create an instance of FlowNode from a JSON string
flow_node_instance = FlowNode.from_json(json)
# print the JSON string representation of the object
print(FlowNode.to_json())

# convert the object into a dict
flow_node_dict = flow_node_instance.to_dict()
# create an instance of FlowNode from a dict
flow_node_from_dict = FlowNode.from_dict(flow_node_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


