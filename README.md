# Steam Dataset Analyzer

## Dataset Setup
### Download
Download zip from [Steam Kaggle Dataset](https://www.kaggle.com/datasets/nikdavis/steam-store-games?resource=download) 
in [📁 
infrastructure 
package](src/main/java/com/melodev/reactivesteamanalyzer/infrastructure) 

<details>
<summary>Curl Alternative</summary>

```bash
curl -L -o ~/src/main/java/com/melodev/reactivesteamanalyzer/infrastructure/archive.zip  https://www.kaggle.
com/api/v1/datasets/download/nikdavis/steam-store-games
```
</details>

### Unzip and remove not used datasets
Unzip `archive.zip` and only maintain `steam.csv` & `steam_support_info.csv` in the infrastructure package

### Rename
Rename `steam.csv` to `data.csv` and `steam_support_info.csv` to `support_data.csv`.

## What this does?
List the top 5 games with more reputation aggregated with their website page.

We will rank the reputation based on the following formula:
```latex
Reputation = (positive scale) * (positive ratings - negative ratings)
```
The positive scale will be based on the percentage of positive ratings over all the total reputation
```latex
percentage = (positive ratings / all ratings) * 100

if the total of ratings = 0 => positive scale = 0

else
for percentage < 50 => positive scale = 1
for percentage < 70 => positive scale = 2
for percentage < 90 => positive scale = 3
for percentage < 95 => positive scale = 4
for percentage <= 100 => positive scale = 5
```

## Run application
```bash
mvn spring-boot:run
```