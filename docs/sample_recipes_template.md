# Community Sample Recipe JSON Template

Contributors can propose curated offline starter recipe sets using the schema below. Validate your file locally before opening a pull request:

```bash
python scripts/validate_sample_recipes_json.py path/to/recipes.json
```

## Example Structure

```json
{
  "recipes": [
    {
      "name": "Simple Jeera Rice",
      "chef": "Home Kitchen",
      "category": "Main Course",
      "servings": 2,
      "prepTimeMinutes": 10,
      "cookTimeMinutes": 15,
      "ingredients": "1 cup basmati rice\n1 tsp cumin seeds\n1 tbsp ghee\n2 cups water\nSalt to taste",
      "instructions": "Wash and soak rice for 15 minutes.\nCrackling cumin in ghee, add drained rice, water, and salt.\nSimmer covered until fluffy."
    }
  ]
}
```
