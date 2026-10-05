# IngestUrlRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**url** | **str** |  | 

## Example

```python
from holos_sdk.models.ingest_url_request import IngestUrlRequest

# TODO update the JSON string below
json = "{}"
# create an instance of IngestUrlRequest from a JSON string
ingest_url_request_instance = IngestUrlRequest.from_json(json)
# print the JSON string representation of the object
print(IngestUrlRequest.to_json())

# convert the object into a dict
ingest_url_request_dict = ingest_url_request_instance.to_dict()
# create an instance of IngestUrlRequest from a dict
ingest_url_request_from_dict = IngestUrlRequest.from_dict(ingest_url_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


