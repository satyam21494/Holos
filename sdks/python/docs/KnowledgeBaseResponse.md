# KnowledgeBaseResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**knowledge_base_id** | **str** |  | [optional] 
**tenant_id** | **str** |  | [optional] 
**name** | **str** |  | [optional] 
**source_type** | **str** |  | [optional] 
**sync_schedule** | **str** |  | [optional] 
**source_ref** | **str** |  | [optional] 
**last_synced_at** | **datetime** |  | [optional] 
**created_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.knowledge_base_response import KnowledgeBaseResponse

# TODO update the JSON string below
json = "{}"
# create an instance of KnowledgeBaseResponse from a JSON string
knowledge_base_response_instance = KnowledgeBaseResponse.from_json(json)
# print the JSON string representation of the object
print(KnowledgeBaseResponse.to_json())

# convert the object into a dict
knowledge_base_response_dict = knowledge_base_response_instance.to_dict()
# create an instance of KnowledgeBaseResponse from a dict
knowledge_base_response_from_dict = KnowledgeBaseResponse.from_dict(knowledge_base_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


