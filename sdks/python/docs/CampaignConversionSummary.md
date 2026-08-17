# CampaignConversionSummary


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**total_targets** | **int** |  | [optional] 
**completed_targets** | **int** |  | [optional] 
**converted_targets** | **int** |  | [optional] 
**conversion_rate** | **float** |  | [optional] 

## Example

```python
from holos_sdk.models.campaign_conversion_summary import CampaignConversionSummary

# TODO update the JSON string below
json = "{}"
# create an instance of CampaignConversionSummary from a JSON string
campaign_conversion_summary_instance = CampaignConversionSummary.from_json(json)
# print the JSON string representation of the object
print(CampaignConversionSummary.to_json())

# convert the object into a dict
campaign_conversion_summary_dict = campaign_conversion_summary_instance.to_dict()
# create an instance of CampaignConversionSummary from a dict
campaign_conversion_summary_from_dict = CampaignConversionSummary.from_dict(campaign_conversion_summary_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


