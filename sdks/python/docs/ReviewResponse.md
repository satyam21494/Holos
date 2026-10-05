# ReviewResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**review_id** | **str** |  | [optional] 
**version_id** | **str** |  | [optional] 
**reviewer** | **str** |  | [optional] 
**decision** | **str** |  | [optional] 
**note** | **str** |  | [optional] 
**created_at** | **datetime** |  | [optional] 
**applies_to_current_content** | **bool** |  | [optional] 

## Example

```python
from holos_sdk.models.review_response import ReviewResponse

# TODO update the JSON string below
json = "{}"
# create an instance of ReviewResponse from a JSON string
review_response_instance = ReviewResponse.from_json(json)
# print the JSON string representation of the object
print(ReviewResponse.to_json())

# convert the object into a dict
review_response_dict = review_response_instance.to_dict()
# create an instance of ReviewResponse from a dict
review_response_from_dict = ReviewResponse.from_dict(review_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


