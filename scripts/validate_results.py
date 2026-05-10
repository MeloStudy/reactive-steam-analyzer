import pandas as pd
import os

# --- Reputation Logic ---
def determine_multiplier(percentage):
    if percentage >= 95: return 5
    if percentage >= 90: return 4
    if percentage >= 70: return 3
    if percentage >= 50: return 2
    return 1

def get_positive_scale(positives, negatives):
    total = positives + negatives
    if total == 0: 
        return 0
    
    percentage = (positives / total) * 100
    return determine_multiplier(percentage)

# --- Path Configuration ---
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
BASE_DIR = os.path.dirname(SCRIPT_DIR)

DATA_FILE = os.path.join(BASE_DIR, "src/main/resources/datasets/data.csv")
SUPPORT_FILE = os.path.join(BASE_DIR, "src/main/resources/datasets/support_data.csv")

def validate():
    print("=" * 80)
    print("SCRIPT VALIDATION")
    print("=" * 80)

    if not os.path.exists(DATA_FILE):
        print(f"Error: {DATA_FILE} not found.")
        print("Check if the dataset exists in the resources folder.")
        return

    # 1. Load datasets
    df = pd.read_csv(DATA_FILE)
    support = pd.read_csv(SUPPORT_FILE)

    # 2. Calculate reputation
    df['multiplier'] = df.apply(
        lambda row: get_positive_scale(row['positive_ratings'], row['negative_ratings']), 
        axis=1
    )
    
    df['reputation'] = df['multiplier'] * (df['positive_ratings'] - df['negative_ratings'])

    # 3. Get Top 5
    top_5 = df.nlargest(5, 'reputation')

    # 4. Join with Support Info
    result = top_5.merge(support, left_on='appid', right_on='steam_appid', how='left', validate="many_to_many")

    # 5. Final Print
    print(f"{'Rank':<4} | {'Name':<30} | {'Reputation':<10} | {'Website'}")
    print("-" * 80)
    
    for i, (_, row) in enumerate(result.iterrows(), 1):
        website = row['website'] if pd.notna(row['website']) else "N/A"
        name = row['name'][:30]
        print(f"#{i:<3} | {name:<30} | {int(row['reputation']):<10} | {website}")
    print("-" * 80)

if __name__ == "__main__":
    validate()
