$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080/api'
function New-DemoRecord($route, $data) {
    Invoke-RestMethod -Method Post -Uri "$base/$route" -ContentType 'application/json' -Body ($data | ConvertTo-Json)
}
$movie = New-DemoRecord movies @{title='Orbit'; language='Telugu'; durationMinutes=120}
$hall = New-DemoRecord theatres @{name='Screen 1'; city='Hyderabad'; capacity=6}
$show = New-DemoRecord shows @{movieId=$movie.id; theatreId=$hall.id; startsAt=[DateTime]::UtcNow.AddDays(1).ToString('o'); price=150}
$url = "$base/shows/$($show.id)/seats"
$booking = New-DemoRecord bookings @{showId=$show.id; customer='demo'; seats=@(1,2)}
$booking | ConvertTo-Json
if ($booking.total -ne 300) { throw 'Incorrect total' }
$seats = Invoke-RestMethod -Uri $url
Write-Host "Available after booking - $seats"
if (($seats -join ',') -ne '3,4,5,6') { throw 'Unexpected availability' }
Invoke-RestMethod -Method Patch -Uri "$base/bookings/$($booking.id)/cancel"
$seats = Invoke-RestMethod -Uri $url
Write-Host "Available after cancellation - $seats"
if ($seats.Count -ne 6) { throw 'Seat release failed' }
