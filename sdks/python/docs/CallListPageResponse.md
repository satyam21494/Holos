# CallListPageResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**content** | [**List[CallListRowResponse]**](CallListRowResponse.md) |  | [optional] 
**page** | **int** |  | [optional] 
**size** | **int** |  | [optional] 
**total_elements** | **int** |  | [optional] 
**total_pages** | **int** |  | [optional] 

## Example

```python
from holos_sdk.models.call_list_page_response import CallListPageResponse

# TODO update the JSON string below
json = "{}"
# create an instance of CallListPageResponse from a JSON string
call_list_page_response_instance = CallListPageResponse.from_json(json)
# print the JSON string representation of the object
print(CallListPageResponse.to_json())

# convert the object into a dict
call_list_page_response_dict = call_list_page_response_instance.to_dict()
# create an instance of CallListPageResponse from a dict
call_list_page_response_from_dict = CallListPageResponse.from_dict(call_list_page_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


