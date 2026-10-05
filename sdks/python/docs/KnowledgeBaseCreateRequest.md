# KnowledgeBaseCreateRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**name** | **str** |  | 
**source_type** | **str** |  | 

## Example

```python
from holos_sdk.models.knowledge_base_create_request import KnowledgeBaseCreateRequest

# TODO update the JSON string below
json = "{}"
# create an instance of KnowledgeBaseCreateRequest from a JSON string
knowledge_base_create_request_instance = KnowledgeBaseCreateRequest.from_json(json)
# print the JSON string representation of the object
print(KnowledgeBaseCreateRequest.to_json())

# convert the object into a dict
knowledge_base_create_request_dict = knowledge_base_create_request_instance.to_dict()
# create an instance of KnowledgeBaseCreateRequest from a dict
knowledge_base_create_request_from_dict = KnowledgeBaseCreateRequest.from_dict(knowledge_base_create_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


