# KnowledgeBaseChunkResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**chunk_id** | **str** |  | [optional] 
**knowledge_base_id** | **str** |  | [optional] 
**content** | **str** |  | [optional] 
**source_ref** | **str** |  | [optional] 
**created_at** | **datetime** |  | [optional] 

## Example

```python
from holos_sdk.models.knowledge_base_chunk_response import KnowledgeBaseChunkResponse

# TODO update the JSON string below
json = "{}"
# create an instance of KnowledgeBaseChunkResponse from a JSON string
knowledge_base_chunk_response_instance = KnowledgeBaseChunkResponse.from_json(json)
# print the JSON string representation of the object
print(KnowledgeBaseChunkResponse.to_json())

# convert the object into a dict
knowledge_base_chunk_response_dict = knowledge_base_chunk_response_instance.to_dict()
# create an instance of KnowledgeBaseChunkResponse from a dict
knowledge_base_chunk_response_from_dict = KnowledgeBaseChunkResponse.from_dict(knowledge_base_chunk_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


