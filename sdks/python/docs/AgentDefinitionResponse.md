# AgentDefinitionResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**agent_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**name** | **str** |  | [optional] 
**industry** | **str** |  | [optional] 
**created_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.agent_definition_response import AgentDefinitionResponse

# TODO update the JSON string below
json = "{}"
# create an instance of AgentDefinitionResponse from a JSON string
agent_definition_response_instance = AgentDefinitionResponse.from_json(json)
# print the JSON string representation of the object
print(AgentDefinitionResponse.to_json())

# convert the object into a dict
agent_definition_response_dict = agent_definition_response_instance.to_dict()
# create an instance of AgentDefinitionResponse from a dict
agent_definition_response_from_dict = AgentDefinitionResponse.from_dict(agent_definition_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


