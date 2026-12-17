-- Takes one token and answers 0, or takes none and answers how many milliseconds to wait.
-- We store one number for each caller: the moment at which the bucket will be full again.
-- The clock is the one of Redis, because the clocks of several gateways differ.
local capacity = tonumber(ARGV[1])
local millis_per_token = tonumber(ARGV[2])

local time = redis.call('TIME')
local now = time[1] * 1000 + math.floor(time[2] / 1000)

local full_at = math.max(now, tonumber(redis.call('GET', KEYS[1]) or now))
local full_again_at = full_at + millis_per_token
local wait = full_again_at - now - capacity * millis_per_token
if wait > 0 then
  return math.ceil(wait)
end

-- A full bucket needs no memory, so it disappears by itself.
redis.call('SET', KEYS[1], full_again_at, 'PX', math.ceil(full_again_at - now))
return 0
