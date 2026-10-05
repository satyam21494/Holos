# IngestTextRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**text** | **str** |  | 
**source_ref** | **str** |  | [optional] 

## Example

```python
from holos_sdk.models.ingest_text_request import IngestTextRequest

# TODO update the JSON string below
json = "{}"
# create an instance of IngestTextRequest from a JSON string
ingest_text_request_instance = IngestTextRequest.from_json(json)
# print the JSON string representation of the object
print(IngestTextRequest.to_json())

# convert the object into a dict
ingest_text_request_dict = ingest_text_request_instance.to_dict()
# create an instance of IngestTextRequest from a dict
ingest_text_request_from_dict = IngestTextRequest.from_dict(ingest_text_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


