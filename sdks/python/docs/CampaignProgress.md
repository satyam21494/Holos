# CampaignProgress


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**total** | **int** |  | [optional] 
**completed** | **int** |  | [optional] 
**calling** | **int** |  | [optional] 
**failed** | **int** |  | [optional] 
**completion_rate** | **float** |  | [optional] 

## Example

```python
from holos_sdk.models.campaign_progress import CampaignProgress

# TODO update the JSON string below
json = "{}"
# create an instance of CampaignProgress from a JSON string
campaign_progress_instance = CampaignProgress.from_json(json)
# print the JSON string representation of the object
print(CampaignProgress.to_json())

# convert the object into a dict
campaign_progress_dict = campaign_progress_instance.to_dict()
# create an instance of CampaignProgress from a dict
campaign_progress_from_dict = CampaignProgress.from_dict(campaign_progress_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


