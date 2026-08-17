# AgentDefinitionCreateRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**name** | **str** |  | 
**industry** | **str** |  | 

## Example

```python
from holos_sdk.models.agent_definition_create_request import AgentDefinitionCreateRequest

# TODO update the JSON string below
json = "{}"
# create an instance of AgentDefinitionCreateRequest from a JSON string
agent_definition_create_request_instance = AgentDefinitionCreateRequest.from_json(json)
# print the JSON string representation of the object
print(AgentDefinitionCreateRequest.to_json())

# convert the object into a dict
agent_definition_create_request_dict = agent_definition_create_request_instance.to_dict()
# create an instance of AgentDefinitionCreateRequest from a dict
agent_definition_create_request_from_dict = AgentDefinitionCreateRequest.from_dict(agent_definition_create_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


