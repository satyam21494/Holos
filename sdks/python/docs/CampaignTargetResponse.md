# CampaignTargetResponse


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**id** | **int** |  | [optional] 
**phone_number** | **str** |  | [optional] 
**status** | **str** |  | [optional] 
**call_sid** | **str** |  | [optional] 
**outcome** | **str** |  | [optional] 
**attempt_count** | **int** |  | [optional] 

## Example

```python
from holos_sdk.models.campaign_target_response import CampaignTargetResponse

# TODO update the JSON string below
json = "{}"
# create an instance of CampaignTargetResponse from a JSON string
campaign_target_response_instance = CampaignTargetResponse.from_json(json)
# print the JSON string representation of the object
print(CampaignTargetResponse.to_json())

# convert the object into a dict
campaign_target_response_dict = campaign_target_response_instance.to_dict()
# create an instance of CampaignTargetResponse from a dict
campaign_target_response_from_dict = CampaignTargetResponse.from_dict(campaign_target_response_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


