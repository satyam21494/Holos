# AgentToolResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**name** | **str** |  | [optional] 
**description** | **str** |  | [optional] 
**source** | **str** |  | [optional] 
**workflow_key** | **str** |  | [optional] 
**auth_level** | **str** |  | [optional] 
**pii_class** | **str** |  | [optional] 
**idempotency** | **str** |  | [optional] 
**confirmation_required** | **bool** |  | [optional] 
**timeout_ms** | **int** |  | [optional] 
**max_attempts** | **int** |  | [optional] 
**audit_event_type** | **str** |  | [optional] 
**handoff_on_failure** | **bool** |  | [optional] 
**enabled** | **bool** |  | [optional] 

## Example

```python
from holos_sdk.models.agent_tool_response import AgentToolResponse

# TODO update the JSON string below
json = "{}"
# create an instance of AgentToolResponse from a JSON string
agent_tool_response_instance = AgentToolResponse.from_json(json)
# print the JSON string representation of the object
print(AgentToolResponse.to_json())

# convert the object into a dict
agent_tool_response_dict = agent_tool_response_instance.to_dict()
# create an instance of AgentToolResponse from a dict
agent_tool_response_from_dict = AgentToolResponse.from_dict(agent_tool_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


