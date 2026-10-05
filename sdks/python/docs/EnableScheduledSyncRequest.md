# EnableScheduledSyncRequest


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**cron_schedule** | **str** |  | 

## Example

```python
from holos_sdk.models.enable_scheduled_sync_request import EnableScheduledSyncRequest

# TODO update the JSON string below
json = "{}"
# create an instance of EnableScheduledSyncRequest from a JSON string
enable_scheduled_sync_request_instance = EnableScheduledSyncRequest.from_json(json)
# print the JSON string representation of the object
print(EnableScheduledSyncRequest.to_json())

# convert the object into a dict
enable_scheduled_sync_request_dict = enable_scheduled_sync_request_instance.to_dict()
# create an instance of EnableScheduledSyncRequest from a dict
enable_scheduled_sync_request_from_dict = EnableScheduledSyncRequest.from_dict(enable_scheduled_sync_request_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


