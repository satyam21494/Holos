# ReviewStatusResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**required** | **bool** |  | [optional] 
**distinct_reviewer** | **bool** |  | [optional] 
**approved** | **bool** |  | [optional] 
**blocked_reason** | **str** |  | [optional] 
**reviews** | [**List[ReviewResponse]**](ReviewResponse.md) |  | [optional] 

## Example

```python
from holos_sdk.models.review_status_response import ReviewStatusResponse

# TODO update the JSON string below
json = "{}"
# create an instance of ReviewStatusResponse from a JSON string
review_status_response_instance = ReviewStatusResponse.from_json(json)
# print the JSON string representation of the object
print(ReviewStatusResponse.to_json())

# convert the object into a dict
review_status_response_dict = review_status_response_instance.to_dict()
# create an instance of ReviewStatusResponse from a dict
review_status_response_from_dict = ReviewStatusResponse.from_dict(review_status_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


