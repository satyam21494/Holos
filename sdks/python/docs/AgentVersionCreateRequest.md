# AgentVersionCreateRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**agent_type** | **str** |  | 
**prompt_text** | **str** |  | [optional] 
**graph** | [**FlowGraph**](FlowGraph.md) |  | [optional] 

## Example

```python
from holos_sdk.models.agent_version_create_request import AgentVersionCreateRequest

# TODO update the JSON string below
json = "{}"
# create an instance of AgentVersionCreateRequest from a JSON string
agent_version_create_request_instance = AgentVersionCreateRequest.from_json(json)
# print the JSON string representation of the object
print(AgentVersionCreateRequest.to_json())

# convert the object into a dict
agent_version_create_request_dict = agent_version_create_request_instance.to_dict()
# create an instance of AgentVersionCreateRequest from a dict
agent_version_create_request_from_dict = AgentVersionCreateRequest.from_dict(agent_version_create_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


