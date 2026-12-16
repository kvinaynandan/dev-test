Create an HTTP GET method to fetch information from the articles and article_users databases. The data may span multiple pages, accessible by appending &page=num, where num is the page number.
 
Function Description
Given a string of author, getAuthorHistory must perform the following tasks:
Initialize the history array to store a list of string elements. 
Query https://jsonmock.hackerrank.com/api/article_users?username=<authorName>(replace <authorName>) to retrieve author information in the  data field.
Store the value of the about field from the query response.  If the about field is empty or null, do not store a value for this item.
Query https://jsonmock.hackerrank.com/api/articles?author=<authorName>(replace <authorName>), to retrieve the list of author's articles in the data field.
Add the title from each record returned in the data field to the history array. 
If the title field is null or empty then use the story_title to add in the history array.
If the title and story_title fields are null or empty then ignore the record to add in the history array.
Based on the total_pagescount, fetch all the data (pagination), and repeat steps 4 and 5.
Return the history array.
 
The query response from the website is a JSON response with the following five fields:
page: the current page
per_page: the maximum number of results per page
total: the total number of records in the search result
total_pages: the total number of pages which must be queried to get all the results
data: an array of JSON objects that contain article information
