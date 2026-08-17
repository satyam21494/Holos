# AgentVersionResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**version_id** | **str** |  | [optional] 
**agent_id** | **str** |  | [optional] 
**version_number** | **int** |  | [optional] 
**status** | **str** |  | [optional] 
**agent_type** | **str** |  | [optional] 
**prompt_text** | **str** |  | [optional] 
**graph** | [**FlowGraph**](FlowGraph.md) |  | [optional] 
**created_at** | **datetime** |  | [optional] 
**promoted_at** | **datetime** |  | [optional] 
**promoted_by** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.agent_version_response import AgentVersionResponse

# TODO update the JSON string below
json = "{}"
# create an instance of AgentVersionResponse from a JSON string
agent_version_response_instance = AgentVersionResponse.from_json(json)
# print the JSON string representation of the object
print(AgentVersionResponse.to_json())

# convert the object into a dict
agent_version_response_dict = agent_version_response_instance.to_dict()
# create an instance of AgentVersionResponse from a dict
agent_version_response_from_dict = AgentVersionResponse.from_dict(agent_version_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


