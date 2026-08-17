# AgentVersionPromoteRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**target** | **str** |  | 
**promoted_by** | **str** |  | 

## Example

```python
from holos_sdk.models.agent_version_promote_request import AgentVersionPromoteRequest

# TODO update the JSON string below
json = "{}"
# create an instance of AgentVersionPromoteRequest from a JSON string
agent_version_promote_request_instance = AgentVersionPromoteRequest.from_json(json)
# print the JSON string representation of the object
print(AgentVersionPromoteRequest.to_json())

# convert the object into a dict
agent_version_promote_request_dict = agent_version_promote_request_instance.to_dict()
# create an instance of AgentVersionPromoteRequest from a dict
agent_version_promote_request_from_dict = AgentVersionPromoteRequest.from_dict(agent_version_promote_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


