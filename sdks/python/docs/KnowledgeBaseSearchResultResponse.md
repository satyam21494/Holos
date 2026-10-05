# KnowledgeBaseSearchResultResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**chunk** | [**KnowledgeBaseChunkResponse**](KnowledgeBaseChunkResponse.md) |  | [optional] 
**score** | **float** |  | [optional] 

## Example

```python
from holos_sdk.models.knowledge_base_search_result_response import KnowledgeBaseSearchResultResponse

# TODO update the JSON string below
json = "{}"
# create an instance of KnowledgeBaseSearchResultResponse from a JSON string
knowledge_base_search_result_response_instance = KnowledgeBaseSearchResultResponse.from_json(json)
# print the JSON string representation of the object
print(KnowledgeBaseSearchResultResponse.to_json())

# convert the object into a dict
knowledge_base_search_result_response_dict = knowledge_base_search_result_response_instance.to_dict()
# create an instance of KnowledgeBaseSearchResultResponse from a dict
knowledge_base_search_result_response_from_dict = KnowledgeBaseSearchResultResponse.from_dict(knowledge_base_search_result_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


