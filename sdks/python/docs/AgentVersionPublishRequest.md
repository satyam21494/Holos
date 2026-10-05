# AgentVersionPublishRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**published_by** | **str** |  | 

## Example

```python
from holos_sdk.models.agent_version_publish_request import AgentVersionPublishRequest

# TODO update the JSON string below
json = "{}"
# create an instance of AgentVersionPublishRequest from a JSON string
agent_version_publish_request_instance = AgentVersionPublishRequest.from_json(json)
# print the JSON string representation of the object
print(AgentVersionPublishRequest.to_json())

# convert the object into a dict
agent_version_publish_request_dict = agent_version_publish_request_instance.to_dict()
# create an instance of AgentVersionPublishRequest from a dict
agent_version_publish_request_from_dict = AgentVersionPublishRequest.from_dict(agent_version_publish_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


