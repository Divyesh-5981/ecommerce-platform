-- Redis runs a script without interruption, so two requests cannot both take the last free place.
local cart = KEYS[1]
local product, quantity, max_products, seconds_to_live = ARGV[1], ARGV[2], tonumber(ARGV[3]), ARGV[4]

local is_new = redis.call('HEXISTS', cart, product) == 0
if is_new and redis.call('HLEN', cart) >= max_products then
  return 0
end

redis.call('HSET', cart, product, quantity)
redis.call('EXPIRE', cart, seconds_to_live)
return 1
